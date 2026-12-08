package com.fast.wms.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 入库单明细对象 stock_in_item
 *
 * 主子表结构的子表: 每条明细 = 商品 + 数量 + 批次效期 + 上架库位。
 * 批次号选填, 未填统一存空串(与 inventory 表的约定一致, 避开唯一索引对 NULL 不去重的问题)。
 */
@Data
@TableName("stock_in_item")
public class StockInItem {
    //明细ID(主键)
    @TableId(value = "item_id", type = IdType.AUTO)
    private Long itemId;
    //所属入库单ID(关联stock_in.stock_in_id)
    @TableField("stock_in_id")
    private Long stockInId;
    //商品ID(关联goods.goods_id)
    @TableField("goods_id")
    private Long goodsId;
    //入库数量(必须大于0)
    @TableField("qty")
    private Integer qty;
    //单价(选填, 不能为负, 为后续库存总值统计预留)
    @TableField("price")
    private BigDecimal price;
    //批次号(选填, 未填存空串)
    @TableField("batch_no")
    private String batchNo;
    //生产日期(选填, 格式 yyyy-MM-dd)
    @JsonFormat(pattern = "yyyy-MM-dd")
    @TableField("production_date")
    private Date productionDate;
    //失效日期(选填, 格式 yyyy-MM-dd, 填了不能早于生产日期)
    @JsonFormat(pattern = "yyyy-MM-dd")
    @TableField("expire_date")
    private Date expireDate;
    //上架库位ID(关联location.location_id, 必须属于主单仓库)
    @TableField("location_id")
    private Long locationId;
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