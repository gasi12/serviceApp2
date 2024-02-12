package com.example.serviceApp.customer;

import com.example.serviceApp.EmailServiceImpl;
import com.example.serviceApp.customer.Dto.CustomerAndDevicesDto;
import com.example.serviceApp.customer.Dto.CustomerCreationDto2;
import com.example.serviceApp.customer.Dto.CustomerInfoDto;

import com.example.serviceApp.device.Device;
import com.example.serviceApp.device.DeviceRepository;
import com.example.serviceApp.device.dto.DeviceDto;
import com.example.serviceApp.security.User.User;
import com.example.serviceApp.security.User.UserRepository;
import com.example.serviceApp.serviceRequest.ServiceRequest;
import com.example.serviceApp.serviceRequest.status.StatusHistory;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
    @RequiredArgsConstructor
    public class CustomerService {
    private final DeviceRepository deviceRepository;

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
    private final EmailServiceImpl emailService;

    public void sendEmail() {
        emailService.sendEmail("gussy1258@gmail.com", "TO JEST MAIL Z APKI", "Brawo");
    }

    public CustomerAndDevicesDto findCustomerById(Long id) {
        log.info("before");
        Customer c = customerRepository.getCustomerByIdOrderById(id).orElseThrow();
        List<DeviceDto> deviceDtos = c.getDevices().stream()
                .map(device -> modelMapper.map(device, DeviceDto.class))
                .toList();

        return CustomerAndDevicesDto.builder()
                .id(c.getId())
                .firstName(c.getFirstName())
                .lastName(c.getLastName())
                .phoneNumber(c.getPhoneNumber())
                .devices(deviceDtos)
                .build();


    }

    public CustomerAndDevicesDto findCustomerByPhoneNumber(Long phoneNumber) {
        Customer c = customerRepository.getCustomerWithDevicesByPhoneNumber(phoneNumber).orElseThrow(() ->
                new IllegalArgumentException("Customer with number " + phoneNumber + " not found"));
        List<DeviceDto> deviceDtos = c.getDevices().stream()
                .map(device -> modelMapper.map(device, DeviceDto.class))
                .toList();

        return CustomerAndDevicesDto.builder()
                .id(c.getId())
                .firstName(c.getFirstName())
                .lastName(c.getLastName())
                .phoneNumber(c.getPhoneNumber())
                .devices(deviceDtos)
                .build();
    }

    public Customer findCustomerByIdWithDetails(Long id) {
//        return customerRepository.fetchCustomerWithDevicesAndServiceRequests(id).orElseThrow(() -> new IllegalArgumentException("user with id " + id + " not found"));
        return customerRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("user with id " + id + " not found"));
    }

    public List<CustomerInfoDto> findAllCustomersPageable(Integer page, Integer size) {
        Pageable pageable = PageRequest.of(page, size);
        List<Customer> customers = customerRepository.findAllByIdNotNull(pageable);
        List<CustomerInfoDto> customerDto = new ArrayList<>();
        for (Customer c : customers) {
            customerDto.add(modelMapper.map(c, CustomerInfoDto.class));
        }
        return customerDto;
    }

    public List<CustomerInfoDto> findAllCustomers() {

        List<Customer> customers = customerRepository.findAll();
        List<CustomerInfoDto> customerDto = new ArrayList<>();
        for (Customer c : customers) {
            customerDto.add(modelMapper.map(c, CustomerInfoDto.class));
        }
        return customerDto;
    }


    public CustomerInfoDto editCustomerInfo(Long id, CustomerInfoDto customerInfoDto) {
        Customer customer = customerRepository.getCustomerById(id).orElseThrow();
        if (!customerInfoDto.getPhoneNumber().equals(customer.getPhoneNumber()) &&
                customerRepository.getCustomerByPhoneNumber(customerInfoDto.getPhoneNumber()).isPresent()) {

            throw new IllegalArgumentException("Phone number taken");
        } else {
            if (customerInfoDto.getPhoneNumber() != null)
                customer.setPhoneNumber(customerInfoDto.getPhoneNumber());
            if (customerInfoDto.getFirstName() != null)
                customer.setFirstName(customerInfoDto.getFirstName());
            if (customerInfoDto.getLastName() != null)
                customer.setLastName(customerInfoDto.getLastName());
        }
        return modelMapper.map(customerRepository.save(customer), CustomerInfoDto.class);
    }

    @CacheEvict(value = "services", allEntries = true)
    @Transactional
    public boolean deleteCustomerById(Long id) {
        if (customerRepository.existsById(id)) {
            customerRepository.deleteById(id);
            return true;
        } else
            return false;
    }


    @Transactional
    @CacheEvict(value = "services", allEntries = true)
    public CustomerCreationDto2 createCustomer3ipol4(CustomerCreationDto2 customerDto) {
        if (customerDto.getDevice() != null && customerDto.getDevice().getDeviceType() == null) {
            throw new IllegalArgumentException("device type needed");//todo enum validator nedded
        }
        log.info("Select creation customer");
        Customer handledCustomer = customerRepository.getCustomerWithDevicesByPhoneNumber(customerDto.getCustomer().getPhoneNumber())
                .orElseGet(() -> createNewCustomer(customerDto));
        if (customerDto.getDevice() != null) {
            handleDevice(customerDto, handledCustomer);
        }
        Customer c = customerRepository.save(handledCustomer);
        log.info("map customer");
        CustomerCreationDto2 mapped = CustomerCreationDto2
                .builder()
                .customer(CustomerCreationDto2.
                        CustomerCreationDto
                        .builder()
                        .id(c.getId())
                        .firstName(c.getFirstName())
                        .lastName(c.getLastName())
                        .phoneNumber(c.getPhoneNumber()).build())
                .build();
        if (customerDto.getDevice() != null) {
            log.info("map device");
            String deviceSerialNumber = customerDto.getDevice().getDeviceSerialNumber();
            Device matchedDevice = c.getDevices().stream()
                    .filter(device -> device.getDeviceSerialNumber().equals(deviceSerialNumber))
                    .findFirst()
                    .orElseThrow();

            mapped.setDevice(modelMapper.map(matchedDevice, CustomerCreationDto2.DeviceCreationDto.class));
            if (customerDto.getServiceRequest() != null) {
                log.info("map sr");
                List<ServiceRequest> serviceRequests = matchedDevice.getServiceRequestList();
                if (!serviceRequests.isEmpty()) {
                    ServiceRequest mappedRequest = serviceRequests.get(serviceRequests.size() - 1);
                    mapped.setServiceRequest(modelMapper.map(mappedRequest, CustomerCreationDto2.ServiceRequestCreationDto.class));
                }
            }
        }
        return mapped;
    }






    private Customer createNewCustomer(CustomerCreationDto2 customerDto) {
        Customer customer = new Customer();
        customer.setFirstName(customerDto.getCustomer().getFirstName());
        customer.setLastName(customerDto.getCustomer().getLastName());
        customer.setPhoneNumber(customerDto.getCustomer().getPhoneNumber());
        customer.setDevices(new ArrayList<>());
        return customer;
    }

    private void handleDevice(CustomerCreationDto2 customerDto, Customer handledCustomer) {
        log.info("select device");
        Device existingDevice;
        Optional<Device> optionalDevice = deviceRepository.getDeviceByDeviceSerialNumber(customerDto.getDevice().getDeviceSerialNumber());
        existingDevice = optionalDevice.orElseGet(() -> buildDevice(modelMapper.map(customerDto.getDevice(), DeviceDto.class)));

            if (customerDto.getServiceRequest() != null) {
                handleServiceRequest(customerDto, handledCustomer, existingDevice);
            } else {
                addDeviceWithoutServiceRequest(handledCustomer,existingDevice);
            }
    }

    private void handleServiceRequest(CustomerCreationDto2 customerDto, Customer handledCustomer, Device existingDevice) {
        log.info("handleservicerequest");
        ServiceRequest newService = createNewService(customerDto);
        newService.setDevice(existingDevice);
        existingDevice.getServiceRequestList().add(newService);
        existingDevice.setCustomer(handledCustomer);
        handledCustomer.getDevices().add(existingDevice);
    }

    private ServiceRequest createNewService(CustomerCreationDto2 customerDto) {
        log.info("create new service user select");
           User u = userRepository.findByEmail(SecurityContextHolder.getContext().getAuthentication().getName()).orElseThrow(()->new IllegalArgumentException());
        ServiceRequest newService = ServiceRequest.builder()
                .startDate(LocalDateTime.now())
                .lastStatus(ServiceRequest.Status.PENDING)
                .description(customerDto.getServiceRequest().getDescription())
                .price(customerDto.getServiceRequest().getPrice())
                .user(u)
                .build();

        List<StatusHistory> list = new ArrayList<>();
        StatusHistory status = new StatusHistory(ServiceRequest.Status.PENDING, "Request created", newService, LocalDateTime.now());
        list.add(status);
        newService.setStatusHistory(list);
        return newService;
    }

    private void addDeviceWithoutServiceRequest( Customer handledCustomer,Device existingDevice) {


            handledCustomer.getDevices().add(existingDevice);
            existingDevice.setCustomer(handledCustomer);

    }

private Device buildDevice(DeviceDto deviceDto){

    return Device.builder()
            .deviceName(deviceDto.getDeviceName())
            .deviceType(deviceDto.getDeviceType())
            .deviceSerialNumber(deviceDto.getDeviceSerialNumber())
            .serviceRequestList(new ArrayList<>())
            .build();
}



    public List<ServiceRequest> getServiceRequestsForCustomer() {
        Long phoneNumber = Long.parseLong(SecurityContextHolder.getContext().getAuthentication().getName());
        Customer customer = customerRepository.getCustomerByPhoneNumber(phoneNumber).orElseThrow(()->new IllegalArgumentException());

        return customer.getDevices().stream()
                .flatMap(device -> device.getServiceRequestList().stream())
                .peek(serviceRequest -> serviceRequest.setStatusHistory(null)) // Set StatusHistory to null
                .collect(Collectors.toList());
    }

}
