
package com.solvio.service;

import org.springframework.stereotype.Service;

import com.solvio.dto.ProfileUpdateRequest;
import com.solvio.entity.User;
import com.solvio.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getUserProfile(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User profile not found"));
    }

    public User updateUserProfile(
            String email,
            ProfileUpdateRequest updatedUser) {

        User user = getUserProfile(email);

        if (updatedUser.getFullName() != null) {
            user.setFullName(updatedUser.getFullName());
        }

        if (updatedUser.getPhone() != null) {
            user.setPhone(updatedUser.getPhone());
        }

        if (updatedUser.getAddress() != null) {
            user.setAddress(updatedUser.getAddress());
        }

        if (updatedUser.getCity() != null) {
            user.setCity(updatedUser.getCity());
        }

        if (updatedUser.getState() != null) {
            user.setState(updatedUser.getState());
        }

        if (updatedUser.getPincode() != null) {
            user.setPincode(updatedUser.getPincode());
        }

        if (updatedUser.getProfileImage() != null) {
            user.setProfileImage(updatedUser.getProfileImage());
        }

        return userRepository.save(user);
    }
}
