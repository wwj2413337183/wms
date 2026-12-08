package com.fast.wms.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;


import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 仓库对象 warehouse
 *
 * 仓库→库区→库位三级结构的顶层。
 * selectWarehouseTree 查询时后端把下属库区(及库位)组装进 children 返回三级树, 前端直接渲染。
 */
@Data
@TableName("warehouse")
public class Warehouse {
    //仓库ID(主键)
    @TableId(value = "warehouse_id", type = IdType.AUTO)
    private Long warehouseId;
    //仓库编码(全局唯一)
    @TableField("warehouse_code")
    private String warehouseCode;
    //仓库名称
    @TableField("warehouse_name")
    private String warehouseName;
    //仓库地址
    @TableField("address")
    private String address;
    //创建时间(插入时由数据库 DEFAULT CURRENT_TIMESTAMP 自动填充, 后端不用手动赋值)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("create_time")
    private Date createTime;
    //备注
    @TableField("remark")
    private String remark;
    //下属库区列表(非数据库字段, 三级树形结构组装使用, 查询时初始化为空列表避免前端判空)
    @TableField(exist = false)
    private List<Area> children = new ArrayList<Area>();
}