package br.com.mydocs.awsupload.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserInfoCache {
    private String userId;
    private String tenantId;
    private String name;
    private String email;
    private String roles;
}
