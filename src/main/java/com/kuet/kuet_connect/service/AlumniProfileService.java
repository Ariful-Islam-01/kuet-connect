package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.dto.AlumniProfileUpdateDto;
import com.kuet.kuet_connect.entity.AlumniProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface AlumniProfileService {
    AlumniProfile getProfileByUserId(Long userId);
    AlumniProfile getProfileById(Long id);
    AlumniProfile createProfile(Long userId, AlumniProfileUpdateDto dto);
    AlumniProfile updateProfile(Long userId, AlumniProfileUpdateDto dto);
    Page<AlumniProfile> searchAlumni(String name, String department, Integer passingYear, String company, Boolean verifiedOnly, Pageable pageable);
    List<String> getAvailableDepartments();
}
