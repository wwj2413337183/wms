package com.fast.wms.domain;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * 客户对象 customer
 *
 * EasyExcel 导出说明:
 * 1. 加了 @ExcelProperty 的字段会导出到 Excel, 注解里的中文就是 Excel 的列头
 * 2. 加了 @ExcelIgnore 的字段不导出(主键这类系统内部字段没必要给用户看)
 * 3. 字段的声明顺序 = Excel 的列顺序
 */
@Data
@TableName("customer")
public class Customer {
    //客户ID(主键, 仅系统内部使用, 不导出)
    @ExcelIgnore
    @TableId(value = "customer_id", type = IdType.AUTO)
    private Long customerId;
    //客户名称
    @ExcelProperty("客户名称")
    @TableField("customer_name")
    private String customerName;
    //联系人
    @ExcelProperty("联系人")
    @TableField("contact")
    private String contact;
    //联系电话
    @ExcelProperty("联系电话")
    @TableField("phone")
    private String phone;
    //地址
    @ExcelProperty("地址")
    @TableField("address")
    private String address;
    //创建者
    @ExcelProperty("创建者")
    @TableField("create_by")
    private String createBy;
    //创建时间(EasyExcel 的 @DateTimeFormat 控制 Excel 里的时间显示格式)
    @ExcelProperty("创建时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("create_time")
    private Date createTime;
    //备注
    @ExcelProperty("备注")
    @TableField("remark")
    private String remark;
}