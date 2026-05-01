package com.example.utils_spring_boot.utils;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.utils_spring_boot.common.exception.ServiceException;

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Component;

/**
 * JSON 工具类
 * <p>
 * 基于 Jackson {@link ObjectMapper} 封装，提供 JSON 序列化与反序列化的静态方法。
 * <ul>
 *     <li>内置 Java 8 时间模块（{@link JavaTimeModule}），支持 {@code LocalDateTime} 等类型</li>
 *     <li>禁用日期时间戳序列化，默认输出 ISO-8601 格式字符串</li>
 *     <li>统一异常处理：可选抛出业务异常（{@link ServiceException}）或运行时异常</li>
 * </ul>
 * <p>
 */
@Component
public final class JsonUtils {

    /**
     * 复制于 Spring 管理的 ObjectMapper
     */
    private static ObjectMapper instance;

    /**
     * 构造函数注入 Spring 管理的 ObjectMapper
     *
     * @param springObjectMapper Spring 容器的 ObjectMapper Bean
     */
    public JsonUtils(ObjectMapper springObjectMapper) {
        instance = springObjectMapper.copy();
    }

    /**
     * 将对象序列化为 JSON 字符串
     *
     * @param obj 待序列化的对象，可以为任意类型（包括 {@code null}）
     * @return JSON 字符串；若对象为 {@code null}，则返回字符串 {@code "null"}
     * @throws RuntimeException 序列化失败时抛出，包装了 {@link JsonProcessingException}
     */
    public static String toJson(Object obj) {
        return execute(mapper -> mapper.writeValueAsString(obj), null);
    }

    /**
     * 将 JSON 字符串反序列化为指定类型的对象
     *
     * @param json  JSON 字符串
     * @param clazz 目标类型的 Class 对象
     * @param <T>   目标类型
     * @return 反序列化后的对象实例
     * @throws RuntimeException 反序列化失败时抛出，包装了 {@link JsonProcessingException}
     */
    public static <T> T fromJson(String json, Class<T> clazz) {
        return execute(mapper -> mapper.readValue(json, clazz), null);
    }

    /**
     * 将 JSON 字符串反序列化为指定类型的对象，失败时抛出携带自定义消息的业务异常
     *
     * @param json    JSON 字符串
     * @param clazz   目标类型的 Class 对象
     * @param message 反序列化失败时的业务异常提示信息
     * @param <T>     目标类型
     * @return 反序列化后的对象实例
     * @throws ServiceException 反序列化失败且 {@code message} 非空时抛出
     * @throws RuntimeException 反序列化失败且 {@code message} 为空时抛出
     */
    public static <T> T fromJson(String json, Class<T> clazz, String message) {
        return execute(mapper -> mapper.readValue(json, clazz), message);
    }

    /**
     * 将 JSON 字符串反序列化为复杂泛型类型的对象
     * <p>
     * 适用于带泛型的复杂类型，例如：
     * <pre>{@code
     *     List<User> users = JsonUtils.fromJson(json, new TypeReference<List<User>>() {});
     *     Map<String, Object> map = JsonUtils.fromJson(json, new TypeReference<Map<String, Object>>() {});
     * }</pre>
     *
     * @param json JSON 字符串
     * @param type 目标类型的 {@link TypeReference} 引用，用于保留泛型信息
     * @param <T>  目标类型
     * @return 反序列化后的对象实例
     * @throws RuntimeException 反序列化失败时抛出，包装了 {@link JsonProcessingException}
     */
    public static <T> T fromJson(String json, TypeReference<T> type) {
        return execute(mapper -> mapper.readValue(json, type), null);
    }

    /**
     * 将 JSON 字符串反序列化为复杂泛型类型的对象，失败时抛出携带自定义消息的业务异常
     * <p>
     * 适用于带泛型的复杂类型，例如：
     * <pre>{@code
     *     List<User> users = JsonUtils.fromJson(json, new TypeReference<List<User>>() {}, "用户列表解析失败");
     * }</pre>
     *
     * @param json    JSON 字符串
     * @param type    目标类型的 {@link TypeReference} 引用，用于保留泛型信息
     * @param message 反序列化失败时的业务异常提示信息
     * @param <T>     目标类型
     * @return 反序列化后的对象实例
     * @throws ServiceException 反序列化失败且 {@code message} 非空时抛出
     * @throws RuntimeException 反序列化失败且 {@code message} 为空时抛出
     */
    public static <T> T fromJson(String json, TypeReference<T> type, String message) {
        return execute(mapper -> mapper.readValue(json, type), message);
    }

    /**
     * 核心执行器：统一异常处理逻辑
     * <p>
     * 使用 {@link CheckedFunction} 函数式接口包装 Jackson 操作， 将受检异常 {@link JsonProcessingException} 统一转换为：
     * <ul>
     *     <li>若 {@code errMsg} 非空且非空白 → 抛出 {@link ServiceException}（业务异常）</li>
     *     <li>否则 → 抛出 {@link RuntimeException}（通用运行时异常）</li>
     * </ul>
     *
     * @param function 待执行的 Jackson 操作，接收 {@link ObjectMapper}，返回处理结果
     * @param errMsg   自定义错误消息；为 {@code null} 或空白时使用默认错误消息
     * @param <T>      返回值类型
     * @return Jackson 操作的执行结果
     * @throws ServiceException 当 {@code errMsg} 非空且 JSON 处理异常时抛出
     * @throws RuntimeException 当 {@code errMsg} 为空且 JSON 处理异常时抛出
     */
    private static <T> T execute(CheckedFunction<ObjectMapper, T> function, String errMsg) {
        try {
            return function.apply(instance);
        } catch (JsonProcessingException e) {
            if (errMsg != null && !errMsg.isBlank()) {
                // 异常信息不为空则抛出业务异常
                throw new ServiceException(errMsg, e);
            }
            // 异常信息为空则抛出运行时异常
            throw new RuntimeException("JSON process error", e);
        }
    }

    /**
     * 受检函数式接口
     * <p>
     * 类似于 {@link java.util.function.Function}，但允许抛出 {@link JsonProcessingException} 受检异常， 使得 lambda
     * 表达式中可以直接调用 Jackson 的序列化/反序列化方法而无需在调用处捕获异常。
     *
     * @param <T> 输入参数类型（此处为 {@link ObjectMapper}）
     * @param <R> 返回值类型
     */
    @FunctionalInterface
    private interface CheckedFunction<T, R> {

        /**
         * 执行函数逻辑
         *
         * @param t 输入参数（{@link ObjectMapper} 实例）
         * @return 处理结果
         * @throws JsonProcessingException JSON 序列化或反序列化过程中发生异常
         */
        R apply(T t) throws JsonProcessingException;
    }

    /**
     * 获取内部共享的 {@link ObjectMapper} 实例
     * <p>
     * <strong>注意：</strong>请勿修改返回实例的配置（如注册新模块、更改特性），
     * 否则会影响所有通过 {@code JsonUtils} 进行的 JSON 操作。 如需自定义配置，请通过 {@link ObjectMapper#copy()} 创建副本后修改。
     *
     * @return 全局共享的 {@link ObjectMapper} 实例
     */
    public static ObjectMapper getMapper() {
        return instance;
    }
}