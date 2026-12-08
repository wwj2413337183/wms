package com.fast.wms.controller;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.Customer;
import com.fast.wms.service.ICustomerService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * 客户相关
 */
@RestController
@RequestMapping("/wms/customer")
public class CustomerController extends BaseController {
    @Resource
    private ICustomerService customerService;

    /**
     * 查询客户列表
     */
    @GetMapping("/selectCustomerList")
    public TableDataInfo selectCustomerList(Customer customer) {
        Page<Customer> page = startPage();
        page = customerService.selectCustomerList(page, customer);
        return getDataTable(page);
    }

    /**
     * 根据客户ID查询客户信息
     */
    @GetMapping("/selectCustomerByCustomerId/{customerId}")
    public AjaxResult selectCustomerByCustomerId(@PathVariable Long customerId) {
        return success(customerService.selectCustomerByCustomerId(customerId));
    }

    /**
     * 新增客户
     */
    @PostMapping("/insertCustomer")
    public AjaxResult insertCustomer(@RequestBody Customer customer) {
        return toAjax(customerService.insertCustomer(customer));
    }

    /**
     * 修改客户
     */
    @PutMapping("/updateCustomer")
    public AjaxResult updateCustomer(@RequestBody Customer customer) {
        return toAjax(customerService.updateCustomer(customer));
    }

    /**
     * 删除客户
     */
    @DeleteMapping("/deleteCustomerByCustomerIds/{customerIds}")
    public AjaxResult deleteCustomerByCustomerIds(@PathVariable Long[] customerIds) {
        return toAjax(customerService.deleteCustomerByCustomerIds(customerIds));
    }

    /**
     * 导出客户Excel表
     */
    @GetMapping("/export")
    public void export(Customer customer, HttpServletResponse response) throws IOException {
        // 根据条件查询全部数据(不分页)
        List<Customer> list = customerService.selectCustomerList(customer);

        // 设置响应头, 以及指定文件名称
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("客户数据", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        EasyExcel.write(response.getOutputStream(), Customer.class).sheet("客户").doWrite(list);
    }

    /**
     * 下载导入模板
     */
    @GetMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response) throws IOException {
        //设置响应头
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("客户导入模板", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        //构造一条示例数据
        Customer demo = new Customer();
        demo.setCustomerName("示例客户有限公司");
        demo.setContact("张三");
        demo.setPhone("13699996666");
        demo.setAddress("xx省xx市xx区xx路xx号");
        demo.setRemark("示例备注");
        //把示例数据写入到模板文件中
        EasyExcel.write(response.getOutputStream(), Customer.class)
                .sheet("客户").doWrite(Collections.singletonList(demo));
    }

    /**
     * 导入客户Excel
     */
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file) throws IOException {
        // 判断是否上传了文件
        if (file == null || file.isEmpty()) {
            return error("上传文件不能为空");
        }

        // EasyExcel同步
        List<Customer> list = EasyExcel.read(file.getInputStream()).head(Customer.class).sheet().doReadSync();
        return customerService.importCustomer(list);

    }
}