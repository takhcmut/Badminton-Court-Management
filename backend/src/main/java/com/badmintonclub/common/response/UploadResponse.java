package com.badmintonclub.common.response;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadResponse {
    private String url;       // URL public for FE to save to photo[]
    private String filename;  // filename on server, used for delete file later
    private Long bytes;
    private String contentType;
}