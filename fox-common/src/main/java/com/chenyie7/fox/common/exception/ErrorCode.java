package com.chenyie7.fox.common.exception;

/**
 * 错误码接口。各业务模块可实现该接口定义自己的错误码。
 * <p>
 * 错误码格式参考阿里巴巴规范：来源字母 + 2 位模块编号 + 3 位错误序号，如 A11000。
 * <ul>
 *     <li>第 1 位字母：错误来源，A=用户端错误，B=系统执行出错，C=第三方服务出错</li>
 *     <li>第 2-3 位数字：系统模块编号，10=通用，11=认证，12=用户，13=视频，14=互动，
 *     15=搜索，16=管理后台，17=文件，90=系统</li>
 *     <li>第 4-6 位数字：模块内错误标识和序号</li>
 * </ul>
 */
public interface ErrorCode {

    String getCode();

    String getMessage();
}
