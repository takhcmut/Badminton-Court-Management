package com.badmintonclub.common.response;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadResponse {
    private String url;       // URL public để FE lưu vào photos[]
    private String filename;  // tên file đã lưu
    private Long bytes;
    private String contentType;
}