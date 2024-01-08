package com.example.serviceApp.customer.Dto.devicedto;

import com.example.serviceApp.device.Device;
import com.example.serviceApp.device.dto.DeviceDto;
import com.example.serviceApp.device.dto.DeviceDtoWithServices;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@Builder
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerCreationDtoResponse implements Serializable {
    private CustomerCreationDto customer;
    private DeviceDto device;
    private ServiceRequestCreationDto serviceRequest;

    @Data
    @AllArgsConstructor
    @Builder
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CustomerCreationDto implements Serializable{

        private Long id;
        @NotNull(message = "First name is required.")
        private String firstName;
        @NotNull(message = "Last name is required.")
        private String lastName;
        @NotNull(message = "Phone number is required.")
        private Long phoneNumber;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ServiceRequestCreationDto implements Serializable {

        private Long id;
        @NotBlank(message = "Description is required.")
        private String description;
        @NotNull(message = "Price is required.")
        private Long price;
    }
}
