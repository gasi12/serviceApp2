package com.example.serviceApp.security.auth;

import com.example.serviceApp.EmailServiceImpl;
import com.example.serviceApp.UserImplementation;
import com.example.serviceApp.customExeptions.BadStatusException;
import com.example.serviceApp.customExeptions.PasswordChangeRequiredException;
import com.example.serviceApp.customer.Customer;
import com.example.serviceApp.customer.CustomerRepository;
import com.example.serviceApp.security.User.Role;
import com.example.serviceApp.security.User.User;
import com.example.serviceApp.security.User.UserRepository;
import com.example.serviceApp.security.auth.Dto.*;
import com.example.serviceApp.security.config.JwtService;

import com.example.serviceApp.security.twilio.TwilioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.math.NumberUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Optional;
import java.util.function.Function;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
private final UserRepository userRepository;
private final CustomerRepository customerRepository;
private final PasswordEncoder passwordEncoder;
private final JwtService jwtService;
private final AuthenticationManager authenticationManager;
private final TwilioService twilioService;
private final EmailServiceImpl emailService;

    public AuthenticationResponse register(UserRegisterRequest request) {
        Optional<User> exist = userRepository.findByEmail(request.getEmail());
        log.info(exist.toString());
        if (exist.isEmpty()){
            throw new IllegalArgumentException("user doesnt exist");
        }
        if (exist.get().getIsPhoneNumberVerified()){
            throw new IllegalArgumentException("user is registered");
        }

        User user = exist.get();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());
        user.setRole(Role.USER);
        user.setIsPhoneNumberVerified(true);
        user.setPasswordChangeRequired(false);

        userRepository.save(user);
        String jwtToken = jwtService.generateToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .refreshToken(refreshToken)
                .username(user.getUsername())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole())
                .build();
    }


    public AuthenticationResponse authenticateUser(AuthenticationRequest request) {
        log.info("email: " +request.getUsername()+", password: "+request.getPassword());


        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        User user = userRepository.findByEmail(request.getUsername()).orElseThrow(()-> new IllegalArgumentException("user not found"));

        if(user.isPasswordChangeRequired()){
            log.info("PASSWORD  CHANGE REQUERIED");
            throw new PasswordChangeRequiredException ("password change required");
        }
        String jwtToken = jwtService.generateToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        return AuthenticationResponse.builder()
                .token(jwtToken)
                .refreshToken(refreshToken)
                .username(user.getUsername())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole())
                .build();
    }


public AuthenticationResponse authenticate(AuthenticationRequest request, Function<String, Optional<? extends UserImplementation>> finder) {
    log.info("Username: " + request.getUsername());

    UserImplementation entity = finder.apply(request.getUsername())
            .orElseThrow(() -> new IllegalArgumentException("Entity not found with username: " + request.getUsername()));
    if(!entity.getIsPhoneNumberVerified()){
        throw new IllegalArgumentException("verify ur phone number");
    }
    if(entity.getPasswordChangeRequired()){
        throw new PasswordChangeRequiredException("change password");
    }

    try {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );
    } catch (AuthenticationException e) {
        throw new BadCredentialsException("Invalid username or password");
    }

    var jwtToken = jwtService.generateToken(entity);
    var refreshToken = jwtService.generateRefreshToken(entity);
log.info(entity.getAuthorities().toString()+ " +" + entity.getRole());
    return AuthenticationResponse.builder()
            .token(jwtToken)
            .refreshToken(refreshToken)
            .username(entity.getUsername())
            .firstName(entity.getFirstName())
            .lastName(entity.getLastName())
            .role(entity.getRole())
            .build();
}
    public AuthenticationResponse refreshAuthentication( RefreshTokenRequest request){

        String refreshToken = request.getRefreshToken();
        UserDetails userDetails = jwtService.getUserDetails(refreshToken);

        if(jwtService.isTokenValid(refreshToken,userDetails) && jwtService.isRefreshToken(refreshToken)) {

            // Cast UserDetails to your implementation class
            UserImplementation entity = (UserImplementation) userDetails;

            String newJwtToken = jwtService.generateToken(userDetails);
            String newRefreshToken = jwtService.generateRefreshToken(userDetails);
            return AuthenticationResponse.builder()
                    .token(newJwtToken)
                    .refreshToken(newRefreshToken)
                    .username(entity.getUsername())
                    .firstName(entity.getFirstName())
                    .lastName(entity.getLastName())
                    .role(entity.getRole())
                    .build();
        } else {
            throw new IllegalArgumentException("token expired");
        }
    }

    public Boolean changeUserPassword(PasswordChangeRequest request) {
        String email = request.getUsername();
        Optional<User> optionalUser = userRepository.findByEmail(email);
log.info(email);
        if (optionalUser.isPresent()) {

            User user = optionalUser.get();
if(!user.getIsPhoneNumberVerified()){
    throw new IllegalArgumentException("register first!");
}
            String oldPassword = request.getOldPassword();
            String newPassword = request.getNewPassword();

            if (passwordEncoder.matches(oldPassword, user.getPassword())||oldPassword == null|| oldPassword.isBlank()) {
                String encodedPassword = passwordEncoder.encode(newPassword);
                user.setPassword(encodedPassword);
                user.setPasswordChangeRequired(false);
                 userRepository.save(user);
                 return true;

            } else {
                throw new IllegalArgumentException("Invalid old password");
            }
        } else {
            throw new IllegalArgumentException("User not found");
        }
    }
    public Boolean changeCustomerPassword(PasswordChangeRequest request) {
        Long phoneNumber = Long.parseLong(request.getUsername());  // Assume phone number is string in request
        Optional<Customer> optionalCustomer = customerRepository.findByPhoneNumber(phoneNumber);

        if (optionalCustomer.isPresent()) {
            Customer customer = optionalCustomer.get();
            if(!customer.getIsPhoneNumberVerified()){
                throw new IllegalArgumentException("verify ur phone number");
            }

            String oldPassword = request.getOldPassword();
            String newPassword = request.getNewPassword();

            if (passwordEncoder.matches(oldPassword, customer.getPassword())||oldPassword == null|| oldPassword.isBlank()) {
                String encodedPassword = passwordEncoder.encode(newPassword);
                customer.setPassword(encodedPassword);
                customer.setPasswordChangeRequired(false);
                 customerRepository.save(customer);
                 return true;

            } else {
                throw new IllegalArgumentException("Invalid old password");
            }
        } else {
            throw new IllegalArgumentException("Customer not found");
        }
    }

    public AuthenticationResponse verifiedCustomerRegister(CustomerRegisterRequest request){
        log.info(request.toString());//todo logowanie hasla
        if(!NumberUtils.isParsable(request.getPhoneNumber())){
            throw new IllegalArgumentException("Invalid phone number");
        }
        Optional<Customer> exist = customerRepository.findByPhoneNumber(Long.parseLong(request.getPhoneNumber()));
        if (exist.isEmpty()||!exist.get().getIsPhoneNumberVerified()){

            throw new IllegalArgumentException("verify first");
        }
        Customer customer = exist.get();
        customer.setFirstName(request.getFirstName());
        customer.setLastName(request.getLastName());
        customer.setPassword(passwordEncoder.encode(request.getPassword()));
        customer.setPhoneNumber(Long.parseLong(request.getPhoneNumber()));
        customer.setRole(Role.CUSTOMER);
        customer.setPasswordChangeRequired(false);
        customerRepository.save(customer);
        String jwtToken = jwtService.generateToken(customer);
        String refreshToken = jwtService.generateRefreshToken(customer);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .refreshToken(refreshToken)
                .username(customer.getUsername())
                .firstName(customer.getFirstName())
                .lastName(customer.getLastName())
                .role(customer.getRole())
                .build();
    }
    public Boolean validateToken(AuthenticationRequest request) throws IOException, InterruptedException{
        Customer customer = customerRepository.findByPhoneNumber(Long.parseLong(request.getUsername()))
                .orElseThrow(() -> new IllegalArgumentException("Customer not found"));

        if (twilioService.validateToken(request.getUsername(),request.getPassword())) {
            customer.setIsPhoneNumberVerified(true);
            customerRepository.save(customer);
            log.info("Customer "+customer.getUsername() +" validated number successfully");
            return true;
        } else {
            return false;
        }
    }
    public RegistrationResponse registerCustomer(CustomerPhoneNumberRequest request)  throws IOException, InterruptedException {
        RegistrationResponse response = new RegistrationResponse();
        if(!NumberUtils.isParsable(request.getPhoneNumber())){
//            response.setStatus(RegistrationStatus.INVALID_PHONE_NUMBER);
//            return response;
            throw new IllegalArgumentException("Invalid phone number");
        }
        Optional<Customer> customerOpt = customerRepository.findByPhoneNumber(Long.parseLong(request.getPhoneNumber()));
        if(customerOpt.isPresent()){
            Customer customer = customerOpt.get();
            if(customer.getPassword() != null){
                throw new IllegalArgumentException("User already registered");
                //response.setStatus(RegistrationStatus.ALREADY_REGISTERED);
            } else {
                if(!customer.getIsPhoneNumberVerified()) {
                    twilioService.sendToken(request.getPhoneNumber());
                    response.setStatus(RegistrationStatus.VERIFICATION_SENT);
                } else {
                    throw new IllegalArgumentException("phone already verified");
                    //response.setStatus(RegistrationStatus.PHONE_NUMBER_ALREADY_VERIFIED);
                }
            }
        } else {
            throw new IllegalArgumentException("customer not found");
           // response.setStatus(RegistrationStatus.CUSTOMER_NOT_FOUND);
        }
        return response;
    }
    public void inviteUser(UserEmailRequest email) {
        Optional<User> user = userRepository.findByEmail(email.getEmail());
        if (user.isPresent()) {
            if (!user.get().getIsPhoneNumberVerified()) {
                log.info("success");
                emailService.sendEmail(email.getEmail(), "Invite", "");
            } else {
                log.info("fail");
                throw new BadStatusException("User is present and verified");
            }
        } else {
            User newUser = new User();
            newUser.setEmail(email.getEmail());
            newUser.setIsPhoneNumberVerified(false);
            newUser.setPasswordChangeRequired(true);
            userRepository.save(newUser);
            log.info("success");
            emailService.sendEmail(email.getEmail(), "Invite", "");
        }
    }

}
