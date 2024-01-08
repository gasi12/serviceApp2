package com.example.serviceApp.customer.Dto.devicedto;

import com.example.serviceApp.device.dto.DeviceDtoWithServices;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerAndDevicesAndServiceRequestsDto implements Serializable {
    private Long id;
    private String firstName;
    private String lastName;
    private Long phoneNumber;
    private DeviceDtoWithServices device;


}