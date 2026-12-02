package kz.tamer.api.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/** reqres добавляет в ответ служебные поля (support, _meta), поэтому ignoreUnknown. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CreateUserResponse {
    private String id;          // в reqres id приходит строкой
    private String name;
    private String job;
    private String createdAt;
}
