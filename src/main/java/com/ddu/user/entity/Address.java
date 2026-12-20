package com.ddu.user.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("address_t")
public class Address implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long addressId;

    private Long parentId;

    private String provinceCode;

    @TableField(exist = false)
    private String provinceName;

    private String cityCode;

    @TableField(exist = false)
    private String cityName;

    private String districtCode;

    @TableField(exist = false)
    private String districtName;

    private String streetCode;

    @TableField(exist = false)
    private String streetName;

    private String detailAddr;

    @TableLogic(value = "N", delval = "Y")
    private String deleteFlag;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
