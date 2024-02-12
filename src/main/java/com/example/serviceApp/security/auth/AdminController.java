package com.example.serviceApp.security.auth;

import com.example.serviceApp.security.User.Role;
import com.example.serviceApp.security.User.User;
import com.example.serviceApp.security.User.UserDto;
import com.example.serviceApp.security.User.UserRepository;
import com.example.serviceApp.security.auth.Dto.UserEmailRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

//@RequestMapping( "/admin")
@Slf4j
@RestController
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AdminController {
    private final AuthService authService;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
@Operation(summary = "podajesz maila, leci zaproszenie na maila, w mailu nie ma nic waznego, ale dopiero po wpisaniu tu maila user sie moze zarejetrowac ")
    @PostMapping("/admin/invite")
    public ResponseEntity registerCustomer(@RequestBody UserEmailRequest request) throws IOException, InterruptedException {
        authService.inviteUser(request);
        log.info("success");
        Map<String, String> response = new HashMap<>();
        response.put("message", "User with email"+request.getEmail()+" successfully");
        return ResponseEntity.ok().body(response);
    }
    @Operation(summary = "lista userow i adminow")
    @GetMapping("/admin/users")
    public List<UserDto> getUsers(@RequestParam(defaultValue = "0") Integer page, @RequestParam(defaultValue = "10") Integer size){
        Pageable pageable = PageRequest.of(page,size);
        return userRepository.findAll(pageable).stream().map((element) -> modelMapper.map(element, UserDto.class)).collect(Collectors.toList());
    }
@Operation(summary = "usuwanie usera/admina")
    @DeleteMapping("/admin/user/{id}")
    public ResponseEntity deleteUserById(@PathVariable Long id){
        if(userRepository.existsById(id)){
            userRepository.deleteById(id);
        return ResponseEntity.ok().build();
        }
        return ResponseEntity.badRequest().build();
    }
    @Operation(summary = "podajesz maila i robisz z tego admina, ktory ma dostep do tego panelu")
    @PostMapping("/admin/user/{id}/admin")
    public UserDto promoteToAdmin(@PathVariable Long id){
        User user =userRepository.findById(id).orElseThrow();
        user.setRole(Role.ADMIN);
        userRepository.save(user);
        return modelMapper.map(user,UserDto.class);
    }
    @Operation(summary = "podajesz maila i robisz z tego zwyklego usera")
    @PostMapping("/admin/user/{id}/user")
    public UserDto promoteToUser(@PathVariable Long id){
        User user =userRepository.findById(id).orElseThrow();
        user.setRole(Role.USER);
        userRepository.save(user);
        return modelMapper.map(user,UserDto.class);
    }
}
