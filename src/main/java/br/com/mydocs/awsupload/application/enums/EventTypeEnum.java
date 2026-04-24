package br.com.mydocs.awsupload.application.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum EventTypeEnum {
    CREATE,
    UPDATE,
    DELETE,
    MOVE,
    PATCH,
    RENAME,
    UPLOAD,
    UNKNOWN
}
