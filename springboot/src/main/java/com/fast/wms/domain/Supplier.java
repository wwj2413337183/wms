package com.fast.wms.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * 供应商对象
 */
@Data
@TableName("supplier")
public class Supplier {
    //供应商ID
    @TableId(value = "supplier_id", type = IdType.AUTO)
    private Long supplierId;
    //供应商编码
    @TableField(value = "supplier_code")
    private String supplierCode;
    //供应商名称
    @TableField(value = "supplier_name")
    private String supplierName;
    //联系人
    @TableField(value = "contact")
    private String contact;
    //联系电话
    @TableField(value = "phone")
    private String phone;
    //地址
    @TableField(value = "address")
    private String address;
    //状态(0停用 1启用)
    @TableField(value = "status")
    private Integer status;
    //创建者
    @TableField(value = "create_by")
    private String createBy;
    //创建时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("create_time")
    private Date createTime;
    //更新者
    @TableField(value = "update_by")
    private String updateBy;
    //更新时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("update_time")
    private Date updateTime;
    //备注
    @TableField(value = "remark")
    private String remark;
}