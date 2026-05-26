package com.eatnow.backend.file.service;

import com.eatnow.backend.file.vo.UploadImageVo;
import org.springframework.web.multipart.MultipartFile;

public interface FileUploadService {

    UploadImageVo uploadImage(MultipartFile file, String type);
}
