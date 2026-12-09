package com.fast.wms.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 盘点单明细对象 stock_check_item
 *
 * 主子表结构的子表: 每条明细 = 库存四维度(仓库继承主单 + 库位 + 商品 + 批次)的一条账面快照。
 * book_qty 创建时固化, 盘点期间发生的出入库不影响已生成的快照;
 * actual_qty 由盘点人录入(未录为NULL, 不能为负), diff_qty 提交时计算(实盘-账面)。
 * 批次号与 inventory 表约定一致: 无批次商品存空串。
 */
@Data
@TableName("stock_check_item")
public class StockCheckItem {
    //明细ID(主键)
    @TableId(value = "item_id", type = IdType.AUTO)
    private Long itemId;
    //所属盘点单ID(关联stock_check.check_id)
    @TableField("check_id")
    private Long checkId;
    //商品ID(关联goods.goods_id)
    @TableField("goods_id")
    private Long goodsId;
    //库位ID(关联location.location_id)
    @TableField("location_id")
    private Long locationId;
    //批次号(无批次商品存空串, 与inventory表约定一致)
    @TableField("batch_no")
    private String batchNo;
    //账面数量(创建时从inventory.qty快照固化)
    @TableField("book_qty")
    private Integer bookQty;
    //实盘数量(盘点人录入, 不能为负, 未录入为NULL)
    @TableField("actual_qty")
    private Integer actualQty;
    //差异数量(实盘-账面, 盘盈为正/盘亏为负, 提交时计算)
    @TableField("diff_qty")
    private Integer diffQty;
    //商品编码(非数据库字段, 详情联表查询填充)
    @TableField(exist = false)
    private String goodsCode;
    //商品名称(非数据库字段, 同上)
    @TableField(exist = false)
    private String goodsName;
    //规格型号(非数据库字段, 同上)
    @TableField(exist = false)
    private String spec;
    //基本单位(非数据库字段, 同上)
    @TableField(exist = false)
    private String unit;
    //库位编码(非数据库字段, 详情联表查询填充, 前端直接显示)
    @TableField(exist = false)
    private String locationCode;
}