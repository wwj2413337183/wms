package com.fast.wms.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 出库单对象 stock_out
 *
 * 主子表结构的主表: 一张出库单 = 主单(单号/类型/客户/仓库/状态) + 多条明细(stock_out_item)。
 * 状态机: 0草稿 → 1待审核 → 2已审核 → 3已出库(终态) / 4已取消(终态), 驳回 1→0。
 *
 * 字段裁剪说明(按需求):
 * 1. 无 update_by/update_time —— 单据创建后不允许脱离状态机随意改动, 无"最后修改人"概念
 * 2. 制单人 create_by 保留 —— 单据类数据需要留痕"是谁开的单"
 * 3. 无 biz_id 通用往来字段 —— 出库只有客户一种往来对象, 直接用 customer_id 挂客户
 */
@Data
@TableName("stock_out")
public class StockOut {
    //出库单ID(主键)
    @TableId(value = "stock_out_id", type = IdType.AUTO)
    private Long stockOutId;
    //出库单号(CK+日期+4位流水, 全系统唯一, 由后端自动生成)
    @TableField("stock_out_no")
    private String stockOutNo;
    //出库类型(1销售出库 2调拨出库 3报废出库 4其他出库)
    @TableField("out_type")
    private Integer outType;
    //客户ID(销售出库必填, 调拨/报废/其他=NULL, 由后端按类型校验)
    @TableField("customer_id")
    private Long customerId;
    //仓库ID(关联warehouse.warehouse_id, 整单共用一个仓库)
    @TableField("warehouse_id")
    private Long warehouseId;
    //总数量(明细数量汇总, 后端计算, 不由前端传入为准)
    @TableField("total_qty")
    private Integer totalQty;
    //状态(0草稿 1待审核 2已审核 3已出库 4已取消)
    @TableField("status")
    private Integer status;
    //制单人(插入时由后端从登录上下文取用户名填充)
    @TableField("create_by")
    private String createBy;
    //创建时间(插入时由数据库 DEFAULT CURRENT_TIMESTAMP 自动填充)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("create_time")
    private Date createTime;
    //备注
    @TableField("remark")
    private String remark;
    //出库明细列表(非数据库字段: 新增/修改时前端传入, 详情查询时后端填充)
    @TableField(exist = false)
    private List<StockOutItem> itemList;
    //仓库名称(非数据库字段, 列表联表查询填充, 前端直接显示)
    @TableField(exist = false)
    private String warehouseName;
    //客户名称(非数据库字段, 列表联表查询填充; 调拨/报废/其他出库为 null, 前端显示 '-')
    @TableField(exist = false)
    private String customerName;
    //创建时间范围-起(非数据库字段, 列表时间段查询条件专用, 格式 yyyy-MM-dd)
    @TableField(exist = false)
    private String beginTime;
    //创建时间范围-止(非数据库字段, 同上)
    @TableField(exist = false)
    private String endTime;
}