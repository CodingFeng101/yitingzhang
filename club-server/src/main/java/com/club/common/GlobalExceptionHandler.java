package com.club.common;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BizException.class)
    Result<Void> business(BizException error) {
        return Result.error(error.getCode(), error.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    Result<Void> validation(MethodArgumentNotValidException error) {
        return Result.error(400, error.getBindingResult().getAllErrors().get(0).getDefaultMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    Result<Void> constraint(ConstraintViolationException error) {
        return Result.error(400, error.getConstraintViolations().iterator().next().getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class, MissingServletRequestPartException.class})
    Result<Void> malformed(Exception error) {
        return Result.error(400, "请求参数格式不正确或缺少必填项");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    Result<Void> tooLarge() {
        return Result.error(400, "文件大小不能超过 20MB");
    }

    @ExceptionHandler(DuplicateKeyException.class)
    Result<Void> duplicate() {
        return Result.error(400, "记录已存在，请检查后重试");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    Result<Void> resource() {
        return Result.error(404, "资源不存在");
    }

    @ExceptionHandler(Exception.class)
    Result<Void> unexpected(Exception error) {
        log.error("处理请求时发生异常", error);
        return Result.error(500, "服务器开小差了");
    }
}
