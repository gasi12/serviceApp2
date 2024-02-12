package com.example.serviceApp.security.auth;


import com.example.serviceApp.UserImplementation;
import com.example.serviceApp.customer.Customer;
import com.example.serviceApp.customer.CustomerRepository;
import com.example.serviceApp.security.User.User;
import com.example.serviceApp.security.User.UserRepository;
import com.example.serviceApp.security.auth.Dto.*;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
@ControllerAdvice("Zadzialo sie tu duzo wiec opisalem co sie zadzialo")
@RequestMapping( "/auth")
@Slf4j
@RestController
@RequiredArgsConstructor
//@RequestMapping()
@CrossOrigin(origins = "*")
public class AuthController {
    private final AuthService authService;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final ModelMapper modelMapper;
    @Operation(summary = "dziala dopiero jak admin zaprosi cie poprzed /admin/invite")
    @PostMapping("/register/user")
    public AuthenticationResponse register(@RequestBody UserRegisterRequest request){
        AuthenticationResponse response = authService.register(request);
       return response;
    }

    @PostMapping("/authenticate/user")
    public AuthenticationResponse authenticateUser(@RequestBody AuthenticationRequest request){
        AuthenticationResponse response = authService.authenticate(request, userRepository::findByEmail);
        return response;
    }
    @PostMapping("/authenticate/customer")
    public AuthenticationResponse authenticateCustomer(@RequestBody AuthenticationRequest request){
        Function<String, Optional<? extends UserImplementation>> finder = userName->{
            try {
                Long phoneNumber = Long.parseLong(request.getUsername());
                return customerRepository.findByPhoneNumber(phoneNumber);
            }
            catch (NumberFormatException e){
                throw new UsernameNotFoundException("Username not found "+ request.getUsername());
            }
        };
        AuthenticationResponse response = authService.authenticate(request,finder);
        return response;
    }

    @PostMapping("/password/user")
    public ResponseEntity changeUserPassword(@RequestBody PasswordChangeRequest request){

        if(authService.changeUserPassword(request)){
            return ResponseEntity.ok().build();
        }
        else {
            return ResponseEntity.badRequest().build();
        }
    }
    @PostMapping("/password/customer")
    public ResponseEntity changeCustomerPassword(@RequestBody PasswordChangeRequest request){

        if(authService.changeCustomerPassword(request)){
            return ResponseEntity.ok().build();
        }
        else {
            return ResponseEntity.badRequest().build();
        }
    }
    @PostMapping("/refresh")
    public AuthenticationResponse refreshAuthentication(@RequestBody RefreshTokenRequest request){
        return authService.refreshAuthentication(request);
    }
    @Operation(summary = "1. Mozesz wyslac sobie smsa z autoryzacja dopiero jak twoj numer pojawi sie w bazie czyli poprzez POST /customer")
    @PostMapping("/register/customer")
    public RegistrationResponse registerCustomer(@RequestBody CustomerPhoneNumberRequest request) throws IOException, InterruptedException {
       return authService.registerCustomer(request);
    }
    @Operation(summary = "2. Tutaj odsylasz swoj number jako username i kod z smsa jako password, nazwy mozna zmienic bo z dupy są")
    @PostMapping("/register/customer/verify")
    public ResponseEntity<Map<String, String>> verifyCustomerPhoneNumber(@RequestBody AuthenticationRequest request) throws IOException, InterruptedException {
        Map<String, String> response = new HashMap<>();
        if (authService.validateToken(request)) {
            response.put("message", "User verified successfully");
            return ResponseEntity.ok().body(response);
        } else {
            response.put("message", "Unable to verify");
            return ResponseEntity.badRequest().body(response);
        }
    }
@Operation(summary = "3. Po weryfikacji poprzez /register/customer/verify dopiero podajesz swoje info i zostajesz zalogowany, to jest standardowa rejestracja, ale poprzedzona weryfikacja w dwoch poprzednich kroach")
    @PostMapping("/register/customer/details")
    public AuthenticationResponse registerCustomerDetails(@RequestBody CustomerRegisterRequest request){
        return authService.verifiedCustomerRegister(request);
    }
}
