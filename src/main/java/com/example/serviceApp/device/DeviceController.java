package com.example.serviceApp.device;


import com.example.serviceApp.device.dto.DeviceDto;
import com.example.serviceApp.device.dto.DeviceDtoWithServices;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "*")
@RestController
@RequiredArgsConstructor
@RequestMapping("/device")
@SecurityRequirement(name = "bearerAuth")
public class DeviceController {
    private final DeviceService deviceService;
    @GetMapping("/serialNumber/{serialNumber}")
    public DeviceDtoWithServices findBySerialNumber(@PathVariable String serialNumber){
     return deviceService.findBySerialNumber(serialNumber);
    }
    @PostMapping("/{customerId}")
    public DeviceDtoWithServices addDeviceToCustomer(@PathVariable Long customerId, @RequestBody DeviceDtoWithServices deviceDtoWithServices){
      return   deviceService.addOrUpdateDeviceToCustomer(customerId, deviceDtoWithServices);
    }

    @DeleteMapping("/{id}")//ok
    public void deleteServiceRequest(@PathVariable Long id) {
        deviceService.deleteById(id);
    }
    @GetMapping("/all")
    public List<DeviceDto> getAllDevices(){
       return deviceService.getAllDevices();
    }
    @GetMapping("/all/pageable")
    public List<DeviceDto> getAllDevices(@RequestParam(defaultValue = "0") Integer page, @RequestParam(defaultValue = "10") Integer pageSize){
        return deviceService.getAllDevicesPageable(page,pageSize);
    }
}
