package com.project.consulation.service.impl;


import com.auth0.jwt.interfaces.Claim;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.project.consulation.common.Result;
import com.project.consulation.compent.JwtTokenService;
import com.project.consulation.domain.dto.UserDto;
import com.project.consulation.domain.entity.Account;
import com.project.consulation.domain.entity.User;
import com.project.consulation.domain.vo.CompanyVo;
import com.project.consulation.mapper.UserMapper;
import com.project.consulation.mapper.UserSequenceGeneratorMapper;
import com.project.consulation.service.UserService;
import com.project.consulation.service.VerifyService;
import com.project.consulation.untils.TimeUntil;
import com.project.consulation.untils.MessageUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-24 07:21
 * @Description: user
 * @Version: 1.0
 */
@Service
@Slf4j
@Transactional(rollbackFor = Exception.class)
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Resource
    private UserMapper userMapper;
    @Resource
    private VerifyService verifyService;

    @Value("${jwt.expire}")
    private long defaultExpireMillis;

    @Value("${login.backend}")
    private boolean loginWithoutCode;
    @Resource
    private JwtTokenService jwtTokenService;
    @Resource
    private UserSequenceGeneratorMapper  userSequenceGeneratorMapper;

    @Override
    public Page<CompanyVo> getCompanyList(Integer pageNo, Integer pageSize) {

        Integer total = userMapper.getCompanyCount();
        List<CompanyVo> companyVos = userMapper.pageList((pageNo - 1) * pageSize, pageSize);

        Page<CompanyVo> companyVoPage = new Page<>();
        companyVoPage.setRecords(companyVos);
        companyVoPage.setTotal(companyVos.size());
        companyVoPage.setTotal(total);

        return companyVoPage;
    }

    @Override
    public Page<User> pageList(String companyName, Integer pageNo, Integer pageSize, String keyword) {
        Page<User> page = new Page<>(pageNo, pageSize);
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<User>().eq(User::getCompanyName, companyName);
        if (StringUtils.isNoneEmpty(keyword)) {
            queryWrapper.like(User::getUserName, keyword).or().like(User::getEmail, keyword).or().like(User::getPosition, keyword);
        }
        queryWrapper.orderByDesc(User::getRegisterTime);
        page = userMapper.selectPage(page, queryWrapper);
        return page;
    }

    @Override
    public Result<Map<String, Object>> register(UserDto userDto) {
        //查询该人员对应的手机号和openid是否已经存在
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getPhone, userDto.getPhone()));
        if (user != null) {
            return Result.fail(MessageUtil.get("user.phoneRegistered"));
        }
        User user1 = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getOpenId, userDto.getOpenId()));
        if (user1 != null) {
            return Result.fail(MessageUtil.get("user.wechatBound"));
        }

        User user2 = User.builder().userName(userDto.getUserName())
                .userCode(generateNextUserCode())
                .phone(userDto.getPhone())
                .position(userDto.getPosition())
                .email(userDto.getEmail())
                .companyName(userDto.getCompanyName())
                .status("正常")
                .openId(userDto.getOpenId()).build();
        int result = userMapper.insert(user2);
        if (result > 0) {
            Map<String, Object> claims = new HashMap<>();
            claims.put("id", user2.getId());
            claims.put("userCode", user2.getUserCode());
            claims.put("userName", user2.getUserName());
            claims.put("companyName", user2.getCompanyName());
            claims.put("phone", user2.getPhone());
            claims.put("position", user2.getPosition());
            claims.put("email", user2.getEmail());
            claims.put("openId", user2.getOpenId());
            //增加一个角色
            claims.put("role", "user");

            String token = jwtTokenService.generateToken(user2.getPhone(), claims);
            //返回给前端的值
            Map<String, Object> hashMap = new HashMap<>();
            hashMap.put("user", user2);
            hashMap.put("token", "Bearer " + token);
            hashMap.put("expiresIn", defaultExpireMillis);

            return Result.payload(hashMap);
        }
        return Result.fail();
    }

    @Override
    public Result<Map<String, Object>> phoneLogin(String phone, String code) {
        //增加一个后门，就是默认所有手机号的验证码输入为88888888，则直接登录
        if (loginWithoutCode && "88888888".equals(code)) {
            return generateToken(phone);
        }

        Map<String, String> result = verifyService.getSmsVerificationCode(phone);
        if (result.isEmpty()) {
            return Result.fail(MessageUtil.get("verify.codeNotFoundPhone"));
        }

        String storedCode = (String) result.get("code");
        String expiredAt = (String) result.get("expired_at");
        String currentTime = TimeUntil.now();

        if (currentTime.compareTo(expiredAt) > 0) {
            verifyService.deleteSmsVerificationCode(phone);
            return Result.fail(MessageUtil.get("verify.codeExpired"));
        }

        if (code.equals(storedCode)) {
            verifyService.deleteSmsVerificationCode(phone);

            return generateToken(phone);

        } else {
            return Result.fail(MessageUtil.get("verify.codeWrong"));
        }
    }


    public Result<Map<String, Object>> generateToken(String phone) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getPhone, phone).eq(User::getDr, 0));
        if (user == null) {
            return Result.fail(MessageUtil.get("user.phoneUserNotFound"));
        } else if (user.getStatus().equals("禁用")) {
            return Result.fail(MessageUtil.get("user.disabled"));
        }

        // 生成token
        // 初始化 JwtTokenService（secret 最少 32 位，否则会报错）
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", user.getId());
        claims.put("userCode", user.getUserCode());
        claims.put("userName", user.getUserName());
        claims.put("companyName", user.getCompanyName());
        claims.put("phone", user.getPhone());
        claims.put("position", user.getPosition());
        claims.put("email", user.getEmail());
        claims.put("openId", user.getOpenId());
        //增加一个角色
        claims.put("role", "user");


        String token = jwtTokenService.generateToken(user.getPhone(), claims);
        //返回给前端的值
        Map<String, Object> hashMap = new HashMap<>();
        hashMap.put("user", user);
        hashMap.put("token", "Bearer " + token);
        hashMap.put("expiresIn", defaultExpireMillis);
        return Result.payload(hashMap);
    }

    @Override
    public Result<Map<String, Object>> wxlogin(String openId) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getOpenId, openId).eq(User::getDr, 0));
        if (user == null) {
            return Result.fail(MessageUtil.get("user.wechatUserNotFound"));
        }
        // 生成token
        // 初始化 JwtTokenService（secret 最少 32 位，否则会报错）
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", user.getId());
        claims.put("userCode", user.getUserCode());
        claims.put("userName", user.getUserName());
        claims.put("companyName", user.getCompanyName());
        claims.put("phone", user.getPhone());
        claims.put("position", user.getPosition());
        claims.put("email", user.getEmail());
        claims.put("openId", user.getOpenId());
        //增加一个角色
        claims.put("role", "user");


        String token = jwtTokenService.generateToken(user.getPhone(), claims);
        //返回给前端的值
        Map<String, Object> hashMap = new HashMap<>();
        hashMap.put("user", user);
        hashMap.put("token", "Bearer " + token);
        hashMap.put("expiresIn", defaultExpireMillis);
        return Result.payload(hashMap);

    }

    @Override
    public Result<Object> getUserInfo(String token) {
        DecodedJWT decodedJWT = jwtTokenService.verifyToken(token);
        Map<String, Claim> claims = decodedJWT.getClaims();
        String role = claimString(claims, "role");
        if ("user".equals(role)) {
            User user = User.builder()
                    .id(claimInteger(claims, "id"))
                    .userCode(claimString(claims, "userCode"))
                    .userName(claimString(claims, "userName"))
                    .companyName(claimString(claims, "companyName"))
                    .phone(claimString(claims, "phone"))
                    .position(claimString(claims, "position"))
                    .email(claimString(claims, "email"))
                    .openId(claimString(claims, "openId"))
                    .build();
            log.info(user.toString());

            return Result.payload(user);
        } else if ("manager".equals(role)) {
            Account account = Account.builder().userName(claimString(claims, "userName")).build();
            return Result.payload(account);
        }
        return null;
    }

    @Override
    public Result<User> getUserInfoByPhone(String phone) {

        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
        if (user == null) {
            return Result.fail(MessageUtil.get("user.phoneUserNotFound"));
        }
        return Result.payload(user);
    }

    @Override
    public Result<Integer> addUserBackend(User user) {
        User user1 = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getPhone, user.getPhone()));
        if (user1 != null) {
            return Result.fail(MessageUtil.get("user.phoneRegistered"));
        }
        User user2 = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, user.getEmail()));
        if (user2 != null) {
            return Result.fail(MessageUtil.get("user.emailRegistered"));
        }
        user.setUserCode(generateNextUserCode());
        return Result.payload(userMapper.insert(user));
    }

    @Override
    public Result<Integer> updateUser(User user) {
        User user1 = userMapper.selectOne(new LambdaQueryWrapper<User>().ne(User::getId, user.getId()).eq(User::getPhone, user.getPhone()));
        if (user1 != null) {
            return Result.fail(MessageUtil.get("user.phoneRegistered"));
        }
        User user2 = userMapper.selectOne(new LambdaQueryWrapper<User>().ne(User::getId, user.getId()).eq(User::getEmail, user.getEmail()));
        if (user2 != null) {
            return Result.fail(MessageUtil.get("user.emailRegistered"));
        }
        int result = userMapper.update(user, new LambdaQueryWrapper<User>().eq(User::getId, user.getId()));

        return Result.payload(result);
    }


    private String generateNextUserCode() {
        String seqDate = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        // 按日期维护序列：当天首次注册时初始化，随后原子递增。
        userSequenceGeneratorMapper.initSeqIfNotExists(seqDate);
        userSequenceGeneratorMapper.incrementSeqValue(seqDate);
        Integer nextValue = userSequenceGeneratorMapper.getSeqValue(seqDate);
        if (nextValue == null) {
            throw new RuntimeException("Failed to generate user code for date: " + seqDate);
        }
        return String.format("U%s%06d", seqDate, nextValue);
    }

    private String claimString(Map<String, Claim> claims, String key) {
        Claim claim = claims.get(key);
        return claim == null ? null : claim.asString();
    }

    private Integer claimInteger(Map<String, Claim> claims, String key) {
        Claim claim = claims.get(key);
        if (claim == null) {
            return null;
        }
        Integer intValue = claim.asInt();
        if (intValue != null) {
            return intValue;
        }
        Long longValue = claim.asLong();
        if (longValue != null) {
            return longValue.intValue();
        }
        String stringValue = claim.asString();
        return stringValue == null ? null : Integer.parseInt(stringValue);
    }
}
