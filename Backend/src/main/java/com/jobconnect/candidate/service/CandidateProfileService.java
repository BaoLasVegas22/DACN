package com.jobconnect.candidate.service;

import com.jobconnect.auth.entity.AccountStatus;
import com.jobconnect.auth.entity.AccountType;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.candidate.dto.*;
import com.jobconnect.candidate.entity.*;
import com.jobconnect.candidate.repository.*;
import com.jobconnect.common.ApiException;
import java.time.Clock;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CandidateProfileService {
    private final UserAccountRepository users;
    private final CandidateProfileRepository profiles;
    private final CandidateCvRepository cvs;
    private final Clock clock;
    private final Path storageDirectory;

    public CandidateProfileService(UserAccountRepository users, CandidateProfileRepository profiles, CandidateCvRepository cvs, Clock clock, @Value("${app.cv-storage-dir:./data/cvs}") String storageDirectory) {
        this.users = users; this.profiles = profiles; this.cvs = cvs; this.clock = clock; this.storageDirectory = Paths.get(storageDirectory).toAbsolutePath().normalize();
    }
    @Transactional(readOnly = true)
    public CandidateProfileResponse profile(String email) { var user = candidate(email); return profiles.findByUser_Id(user.getId()).map(this::profileResponse).orElseGet(() -> new CandidateProfileResponse(user.getId(), user.getFullName(), user.getEmail(), null, null, null, null, null, null)); }
    @Transactional
    public CandidateProfileResponse saveProfile(String email, CandidateProfileRequest request) {
        var user = candidate(email);
        var profile = profiles.findByUser_Id(user.getId()).orElseGet(() -> new CandidateProfileEntity(user, clock.instant()));
        profile.update(clean(request.desiredTitle()), clean(request.phone()), clean(request.location()), clean(request.skills()), clean(request.bio()), clock.instant());
        return profileResponse(profiles.save(profile));
    }
    @Transactional(readOnly = true)
    public List<CandidateCvResponse> cvs(String email) { return cvs.findByUser_IdOrderByCreatedAtDesc(candidate(email).getId()).stream().map(this::cvResponse).toList(); }
    @Transactional
    public CandidateCvResponse addCv(String email, CandidateCvRequest request) {
        var user = candidate(email);
        var existing = cvs.findByUser_IdOrderByCreatedAtDesc(user.getId());
        var cv = new CandidateCvEntity(user, clean(request.fileName()), clean(request.fileUrl()), clock.instant());
        if (existing.isEmpty()) cv.setDefaultCv(true);
        return cvResponse(cvs.save(cv));
    }
    @Transactional
    public CandidateCvResponse uploadCv(String email, MultipartFile file) {
        var user = candidate(email);
        if (file == null || file.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "CV_REQUIRED", "Vui lòng chọn file CV.");
        if (file.getSize() > 5 * 1024 * 1024L) throw new ApiException(HttpStatus.BAD_REQUEST, "CV_TOO_LARGE", "CV không được vượt quá 5MB.");
        var original = file.getOriginalFilename() == null ? "CV" : file.getOriginalFilename().replaceAll("[^a-zA-Z0-9À-ỹ._ -]", "_").trim();
        if (original.isBlank()) original = "CV";
        var key = UUID.randomUUID() + "-" + original;
        try { Files.createDirectories(storageDirectory); file.transferTo(storageDirectory.resolve(key)); }
        catch (IOException ex) { throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "CV_STORAGE_UNAVAILABLE", "Chưa thể lưu CV, vui lòng thử lại."); }
        var cv = new CandidateCvEntity(user, original, null, clock.instant()); cv.setStorageKey(key);
        if (cvs.findByUser_IdOrderByCreatedAtDesc(user.getId()).isEmpty()) cv.setDefaultCv(true);
        cv = cvs.save(cv); cv.setFileUrl("/api/candidate/cvs/" + cv.getId() + "/download"); return cvResponse(cvs.save(cv));
    }
    @Transactional(readOnly = true)
    public Resource downloadCv(String email, Long id) {
        var user = candidate(email); var cv = cvs.findByIdAndUser_Id(id, user.getId()).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CV_NOT_FOUND", "Không tìm thấy CV."));
        if (cv.getStorageKey() == null) throw new ApiException(HttpStatus.NOT_FOUND, "CV_FILE_NOT_FOUND", "CV này chưa có file tải xuống.");
        var resource = new FileSystemResource(storageDirectory.resolve(cv.getStorageKey()).normalize());
        if (!resource.exists()) throw new ApiException(HttpStatus.NOT_FOUND, "CV_FILE_NOT_FOUND", "Không tìm thấy file CV.");
        return resource;
    }
    @Transactional
    public void deleteCv(String email, Long id) { var user = candidate(email); var cv = cvs.findByIdAndUser_Id(id, user.getId()).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CV_NOT_FOUND", "Không tìm thấy CV.")); cvs.delete(cv); if (cv.getStorageKey() != null) try { Files.deleteIfExists(storageDirectory.resolve(cv.getStorageKey()).normalize()); } catch (IOException ignored) { /* Dọn file thất bại không làm hỏng thao tác xoá bản ghi. */ } }
    @Transactional
    public CandidateCvResponse setDefaultCv(String email, Long id) {
        var user = candidate(email);
        var cv = cvs.findByIdAndUser_Id(id, user.getId()).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CV_NOT_FOUND", "Không tìm thấy CV."));
        cvs.findByUser_IdOrderByCreatedAtDesc(user.getId()).forEach(item -> item.setDefaultCv(item.getId().equals(id)));
        return cvResponse(cv);
    }
    private com.jobconnect.auth.entity.UserAccount candidate(String email) { var user = users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).filter(item -> item.getStatus() == AccountStatus.ACTIVE).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED", "Vui lòng đăng nhập.")); if (user.getAccountType() != AccountType.CANDIDATE) throw new ApiException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Chỉ ứng viên mới có thể quản lý hồ sơ."); return user; }
    private CandidateProfileResponse profileResponse(CandidateProfileEntity value) { var user = value.getUser(); return new CandidateProfileResponse(user.getId(), user.getFullName(), user.getEmail(), value.getDesiredTitle(), value.getPhone(), value.getLocation(), value.getSkills(), value.getBio(), value.getUpdatedAt()); }
    private CandidateCvResponse cvResponse(CandidateCvEntity value) { return new CandidateCvResponse(value.getId(), value.getFileName(), value.getFileUrl(), value.isDefaultCv(), value.getCreatedAt()); }
    private String clean(String value) { return value == null ? null : value.trim(); }
}
