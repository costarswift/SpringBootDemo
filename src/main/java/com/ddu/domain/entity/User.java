package com.ddu.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Data
@TableName("user_t")
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long userId;

    private String name;

    private Integer gender;

    private LocalDate birthday;

    private String phone;

    private String email;

    private String identityNumber;

    private Long addressId;

    @TableField(exist = false)
    private Address address;

    @TableLogic(value = "N", delval = "Y")
    private String deleteFlag;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    public Integer getAge() {
        if (birthday == null) {
            return null;
        }
        return Math.toIntExact(ChronoUnit.YEARS.between(birthday, LocalDate.now()));
    }
}
