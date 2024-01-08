package com.example.serviceApp.device.dto;

import com.example.serviceApp.device.Device;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * DTO for {@link Device}
 */
@Data
@AllArgsConstructor
@Builder
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DeviceDto implements Serializable {
    private Long id;

    private String deviceName;

    private String deviceSerialNumber;

    private Device.deviceType deviceType;
}