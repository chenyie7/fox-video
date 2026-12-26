package com.chenyie7.fox.framework.validation;

import java.util.regex.Pattern;

/**
 * 资源相对路径白名单校验：以 / 开头，仅允许 [A-Za-z0-9._~/-]，禁止 //、.. 路径段、反斜杠、百分号编码与查询串。
 */
public final class ResourcePathValidator {

    /**
     * 相对路径校验正则，供 @Pattern 等注解复用。
     */
    public static final String REGEX =
            "^(?!.*//)(?!.*(?:^|/)\\.\\.(?:/|$))/[A-Za-z0-9._~/-]+$";

    /**
     * 可选相对路径校验正则：允许空串或纯空白表示未设置，其余须符合 {@link #REGEX} 白名单。
     */
    public static final String OPTIONAL_REGEX = "^\\s*$|" + REGEX;

    /**
     * 资源相对路径校验失败提示，供 Bean Validation 与 Service 层复用。
     */
    public static final String INVALID_PATH_MESSAGE =
            "头像地址必须为以 / 开头的相对路径，且只能包含字母、数字、._~-/，不能包含 .. 或 //";

    private static final Pattern PATTERN = Pattern.compile(REGEX);

    private ResourcePathValidator() {
    }

    /**
     * 判断路径是否符合资源相对路径白名单。
     */
    public static boolean isValid(String path) {
        return path != null && PATTERN.matcher(path).matches();
    }
}
