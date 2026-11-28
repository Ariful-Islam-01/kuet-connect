package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.dto.AlumniRegisterDto;
import com.kuet.kuet_connect.dto.ChangePasswordDto;
import com.kuet.kuet_connect.dto.StudentRegisterDto;
import com.kuet.kuet_connect.dto.UserProfileDto;
import com.kuet.kuet_connect.dto.UserProfileUpdateDto;
import com.kuet.kuet_connect.entity.User;

import java.util.Optional;

public interface UserService {
    User registerStudent(StudentRegisterDto dto);
    User registerAlumni(AlumniRegisterDto dto);
    Optional<User> findByEmail(String email);
    Optional<User> findById(Long id);
    boolean existsByEmail(String email);
    boolean existsByStudentId(String studentId);

    UserProfileDto getUserProfile(Long userId);
    void updateUserProfile(Long userId, UserProfileUpdateDto dto);
    void changePassword(Long userId, ChangePasswordDto dto);
}
