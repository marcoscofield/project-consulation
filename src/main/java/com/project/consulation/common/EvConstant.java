package com.project.consulation.common;

/**
 * 新能源整体常量配置
 */
public final class EvConstant {

    private EvConstant() {


    }


    public static final class ExceptionPrefix {
        private ExceptionPrefix() {

        }


        public static final String NORMAL_ERROR = "00";

        public static final String CLIENT_ERROR = "01";

        public static final String SERVER_ERROR = "02";

    }

    public static final String EV_VERSION = "1.0.0";
    public static final int YES = 1;
    public static final int NO = 0;
    public static final long SYSNO = 0;
    public static final int CANCLE = -1;
    public static final int EXPIRE = 2;

    public static final String TIMEFORMAT = "yyyyMMddHHmm";

    public static final String TIMEFORMATCHINESE = "yyyy-MM-dd HH:mm:ss";

    public static final String NATIONWIDE = "全国";

    public static final String EV_ASYNC_EXCUTOR = "EV_ASYNC_EXCUTOR";

    public static final String NATIONCODE = "86";


    public static final String NAME_PREFIX = "启源";


    public static final String version = "v1";

    public static final String ERROR_CODE_STYLE = "%s-%s-%d";

    public static final String NUM_SUB = "- 1";

    public static final String NUM_ADD = "+ 1";

    public static final class LoginParam {
        private LoginParam() {

        }

        public static final String FRONTED_LOGINTYPE = "fronted";

        public static final String CONSOLE_LOGINTYPE = "login";

    }

    public static final class HeaderParam {
        private HeaderParam() {

        }

        public static final String AUTHORIZATION = "authorization";
        public static final String APPID = "appId";
        public static final String DEVICEID = "deviceId";


        public static final String ENVIRONMENT = "environment";
        public static final String APPVER = "appVer";

        public static final String APIVER = "apiVer";
        public static final String TYPE = "appType";

        public static final String APP_TYPE = "apptype";

        public static final String APP_VERSION = "appversion";

        public static final String DEVICENAME = "devicename";

        public static final String USERID = "userid";

        public static final String USER_MOBILE = "mobile";

        public static final String USER_INFO = "userinfo";

        public static final String USERTYPE = "usertype";

        public static final String[] PARAMS = new String[]{
                APPID, DEVICEID, ENVIRONMENT, APPVER, TYPE, USERTYPE, USERID

        };

        public static final String SIGN = "sign";
        public static final String APPSECRET = "appSecret";
        public static final String TIMESTAMP = "timestamp";

        public static final String IP = "ip";

    }

    public static final class ApiType {
        private ApiType() {

        }

        /**
         * 提供给B端/企微端的api
         */
        public static final String AdminApi = "adminapi";
        /**
         * 提供给C端小程序、IOS、安卓端调用的api
         */
        public static final String AppApi = "appapi";
        /**
         * 服务间提供feign调用的api
         */
        public static final String MiddleApi = "middleapi";
        /**
         * 对外开放无须鉴权(在网关直接放行)的api
         */
        public static final String OpenApi = "openapi";
    }

    public static final class AppType {
        private AppType() {

        }

        public static final String MP = "mp";

        public static final String APP = "app";
        public static final String PC = "pc";
        public static final String IOS = "ios";
        public static final String ANDROID = "android";

        public static final int PC_NUM = 0;
        public static final int MP_NUM = 1;
        public static final int APP_NUM = 2;


        public static boolean isApp(String type) {
            return type.equals(ANDROID) || type.equals(IOS);
        }

        public static boolean isMp(String type) {
            return type.equals(MP);
        }

    }

    public static final class DomainErrorCode {
        private DomainErrorCode() {

        }
        public static final String BASE_PREFIX = "1001";
        public static final String CMS_PREFIX = "1002";
        public static final String MEMBER_PREFIX = "1004";
        public static final String MARKETING_PREFIX = "1003";
        public static final String SERVICE_PREFIX = "1005";
        public static final String MOBILE_PREFIX = "2001";
        public static final String IAM_PREFIX = "2022";
        public static final String ADMIN_PREFIX = "2032";
        public static final String SUPPORT_PREFIX = "2042";
        public static final String MAINTENANCE_PREFIX = "2052";
//        public static final String SERVICE_PREFIX = "2032";
    }

    public static final class CommonMessage {
        private CommonMessage() {
        }

        public static final String DEFAULT_SUCCESS_MESSAGE = "操作成功";

        public static final String DEFAULT_NULL_MESSAGE = "无数据";

        public static final String DEFAULT_FAIL_MESSAGE = "操作失败";
    }

    public static final class StatisticsField {
        private StatisticsField() {
        }

        public static final String FAVORITES = "favorites";

        public static final String ANSWERS = "answers";

        public static final String PRAISES = "praises";

        public static final String COMMENTS = "comments";

        public static final String HITS = "hits";

        public static final String SHARES = "shares";

        public static final String RECOMMENDS = "recommends";
    }

    public static final class Domain {
        private Domain() {
        }

        public static final String YIZHI_MANAGEMENT = "yizhi-management";      
    }


    /**
     * xxjob常量
     */
    public static final class JobHandler {
        public static final String POINT_EVENT_TASK = "pointEventTask";

        private JobHandler() {
        }

        public static final String MARKETING_ACTIVITY_REDIS = "marketing_activity_redis";

        public static final String CMS_UPDATE_STATISTICS = "cms_update_statistics";

        public static final String MARKETING_UPDATE_STATISTICS = "marketing_update_statistics";

        public static final String CMS_ASYNC_ES = "cms_async_es";

        public static final String CMS_ASYNC_ES_THREE = "cms_async_es_three";

        public static final String CMS_TO_MEMBER = "cmsToMember";


        public static final String CMSARCTIVE = "cmsToMember";

        /**
         * 更新活动状态
         */
        public static final String UPDATEACTIVITYSTATE = "UpdateActivityState";

        /**
         * 活动开始通知提醒
         */
        public static final String ACTIVITYSTARTREMIND = "ActivityStartRemind";

        /**
         * 广告过期自动设置不显示
         */
        public static final String ADNOTDISPLAYED = "ADNOTDISPLAYED";

        /**
         * 文章发布
         */
        public static final String ARTICLEPUSH = "ARTICLEPUSH";


        /**
         * 文章 敏感词处理
         */
        public static final String SENSITIVEWORDS = "SensitiveWords";


        /**
         * 定时更新文章热度
         */
        public static final String UPDATERECOMMENDS = "UPDATERECOMMENDS";


        /**
         * 更新积分状态
         */
        public static final String UPDATE_POINT_LOG_STATE = "updatePointLogStatus";

        /**
         * 积分对账
         */
        public static final String DAY_POINT_STATEMENT = "dayPointStatement";

        /**
         * MQ任务未处理完的重发
         */
        public static final String MQ_REEXCUTEEVENT = "mqReExcuteEvent";

        /**
         * 个人数据统计
         */
        public static final String MEMBER_STATISTICS = "memberStatistics";

        /**
         * 更新会员头像
         */
        public static final String UPDATE_FACE = "updateFace";

        /**
         * 创建活动mq表
         */
        public static final String CREATEDACTIVITYMQTABLE = "CREATEDACTIVITYMQTABLE";

        /**
         * 创建文章mq表
         */
        public static final String CREATEDCMSMQTABLE = "CREATEDCMSMQTABLE";

        /**
         * 批量插入mq表
         */
        public static final String INSERT_MQDETAIL = "insert_mqdetail";


        /**
         * 更新数据到统计表
         */
        public static final String CMS_STATICS = "CMS_STATICS";


        /**
         * 更新昨天到日数据到日统计表
         */
        public static final String CMS_DAY_STATICS_TORROW = "CMS_DAY_STATICS_TORROW";


        /**
         * 更新今天到日数据到日统计表
         */
        public static final String CMS_DAY_STATICS_TODAY = "CMS_DAY_STATICS_TODAY";


        /**
         * 更新数据到会员
         */
        public static final String CMS_MEMBER_STATICS = "CMS_MEMBER_STATICS";


        /**
         * 会员生日权益下发
         */
        public static final String BIRTH_DAY_BENFIT_GRANT = "BIRTH_DAY_BENFIT_GRANT";

        /**
         * 勋章发放
         */
        public static final String MEDAL_GRANT = "MEDAL_GRANT";

        /**
         *更新cac
         */
        public static final String UPDATE_CAC = "UPDATE_CAC";


        /**
         *清理旧的PointRedisData
         */
        public static final String DELETE_POINTREDISDATA = "DELETE_POINTREDISDATA";


        /**
         * 更新积分过期状态
         */
        public static final String UPDATE_POINT_LOG_EXPIRE_STATE = "updatePointLogExpireStatus";

    }

    public static final class MqDealStatus {
        private MqDealStatus() {
        }

        public static final int BEGIN = 0;
        public static final int RUNNING = 1;
        public static final int OK = 2;
        public static final int ERROR = 3;
    }

    public static final class MangerEventType {
        private MangerEventType() {
        }

        public static final int CMS = 1;
        public static final int ACTIVITY = 2;
    }

    public static final class MangerObjType {
        private MangerObjType() {
        }

        public static final int CMS = 1;
        public static final int POST = 2;
        public static final int COMMENT = 3;
        public static final int ACTIVITY = 4;
        public static final int ACTIVITYSIGN = 5;
    }

    public static final class MangerActionType {
        private MangerActionType() {
        }

        public static final int ADD = 1;
        public static final int AUDIT = 2;
        public static final int PUBLISH = 3;
        public static final int DELETE = 4;
        public static final int UPDATE = 5;
        public static final int RECOMMEND = 6;
        public static final int RECOMMENDTOLIST = 7;
    }

    public static final class CmsFilter {
        private CmsFilter() {
        }

        //过滤审核通过
        public static final int SHTG = 0;
        //审核不通过，仅留存记录
        public static final int LCJL = 1;
        //审核不通过，消息拦截
        public static final int XXLJ = 2;
    }

    public static final class SensitiveType {
        private SensitiveType() {
        }

        //全局
        public static final int QJ = 1;

        //cms内容
        public static final int CMS = 2;

        //社区内容
        public static final int POST = 3;

        //群聊内容
        public static final int QLNR = 4;

    }


    public static final class SensitiveWraingType {


        private SensitiveWraingType() {

        }

        //  1:仅留存记录 2:消息拦截

        public static final int NORAML = 0;
        public static final int RECORD_KEEPING = 1;
        public static final int WAYLAY = 2;

    }

    public static final class AuditStatus {
        private AuditStatus() {
        }

        public static final int CG = 1;
        public static final int DSH = 2;
        public static final int SHBTG = 3;
        public static final int DFB = 4;
        public static final int YDB = 5;
    }

    public static final class Num {
        private Num() {
        }

        public static final int MINUS_ONE = -1;
        public static final int ZERO = 0;
        public static final int ONE = 1;
        public static final int TWO = 2;
        public static final int THREE = 3;
        public static final int THOUSAND = 1000;
    }

    public static final class Second {
        private Second() {
        }

        public static final int TWO_MINUTES = 120;
        public static final int FIVE_MINUTES = 300;
    }


}

