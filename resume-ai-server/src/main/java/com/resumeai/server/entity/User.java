package com.resumeai.server.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonProperty;


@Data
@TableName("user")
public class User {


    private Long id;


    private String username;


    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;


}
