package com.project.consulation.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.project.consulation.common.Result;
import com.project.consulation.domain.dto.UserDto;
import com.project.consulation.domain.entity.User;
import com.project.consulation.domain.vo.CompanyVo;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 07:21
 * @Description: user
 * @Version: 1.0
 */
public interface UserService extends IService<User> {

    /*
     * @Description: 获取公司列表
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/8/28 9:08
     */
    public Page<CompanyVo> getCompanyList(Integer pageNo, Integer pageSize);

    /*
     * @Description: 查询某个公司下面对应的人员列表
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/8/28 9:08
     */
    public Page<User> pageList(String companyName,Integer pageNo, Integer pageSize,String keyword);

    /*
     * @Description: 用户注册
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/8/28 9:08
     */
    public Result<Map<String, Object>> register(UserDto userDto);

    /*
     * @Description: 手机号验证码登录
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/8/28 9:08
     */
    public Result<Map<String, Object>> phoneLogin(String phone, String code);

    /*
     * @Description: 微信登录
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/8/28 9:08
     */
    public Result<Map<String, Object>> wxlogin(String openId);


    public Result<Object> getUserInfo(String token);

    /**
     * 根据手机号查询用户信息
     * @param phone
     * @return
     */
    public Result<User> getUserInfoByPhone(String  phone);

    /*
     * @Description: B端增加用户接口
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/9/16 21:10
     */

    public Result<Integer> addUserBackend(User user);


    /*
     * @Description: 修改用户信息
     * @params:
     * @return:
     * @Author: Ranhong
     * @date:  2025/9/16 21:10
     */
    public Result<Integer> updateUser(User user);


}
