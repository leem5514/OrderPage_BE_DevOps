package com.example.ordersystem.common.service;

import com.example.ordersystem.common.dto.CommonErrorDto;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;

@ControllerAdvice
@Slf4j
public class CommonExceptionHandler {

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<CommonErrorDto> resourceNotFoundHandler(NoResourceFoundException e) {
        // 요청 경로와 입력값을 노출하지 않고 누락된 리소스를 404로 분류한다.
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new CommonErrorDto(HttpStatus.NOT_FOUND.value(), "요청한 리소스를 찾을 수 없습니다."));
    }

    // controller 단에서 발생하는 모든 EntityNotFoundException catch
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<CommonErrorDto> entityNotFoundHandler(EntityNotFoundException e) {
        CommonErrorDto commonErrorDto = new CommonErrorDto(HttpStatus.NOT_FOUND.value(), e.getMessage());
        return new ResponseEntity<>(commonErrorDto, HttpStatus.NOT_FOUND);
    }

    // 권한 부족(@PreAuthorize 등)으로 인한 접근 거부는 500이 아니라 403으로 응답해야 한다.
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<CommonErrorDto> accessDeniedHandler(AccessDeniedException e) {
        CommonErrorDto commonErrorDto = new CommonErrorDto(HttpStatus.FORBIDDEN.value(), "접근 권한이 없습니다.");
        return new ResponseEntity<>(commonErrorDto, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<CommonErrorDto> illegalHandler(IllegalArgumentException e) {
        CommonErrorDto commonErrorDto = new CommonErrorDto(HttpStatus.BAD_REQUEST.value(), e.getMessage());
        return new ResponseEntity<>(commonErrorDto, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<CommonErrorDto> unreadableBodyHandler(HttpMessageNotReadableException e) {
        // 잘못된 JSON/숫자 범위/누락된 body는 클라이언트 오류다.
        // Jackson 예외 원문에는 입력값이 들어갈 수 있어 로그와 응답에 포함하지 않는다.
        CommonErrorDto error = new CommonErrorDto(HttpStatus.BAD_REQUEST.value(), "요청 본문을 확인해주세요.");
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<CommonErrorDto> validHandler(MethodArgumentNotValidException e) {
        // BindingResult의 예외 문자열에는 거절된 비밀번호 등 입력값이 포함될 수 있다.
        CommonErrorDto commonErrorDto = new CommonErrorDto(HttpStatus.BAD_REQUEST.value(), "입력값을 확인해주세요.");
        return new ResponseEntity<>(commonErrorDto, HttpStatus.BAD_REQUEST);
    }

    // 동시 요청끼리 겹쳐서(레이스) 외래키 제약 등 DB 무결성 제약을 위반한 경우, 500 대신
    // 409(Conflict)로 응답한다. 각 서비스에서 사전 체크로 최대한 걸러내지만, 그 체크와 실제 커밋
    // 사이의 아주 좁은 타이밍에 다른 트랜잭션이 끼어드는 잔여 레이스에 대한 최후 방어선이다.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<CommonErrorDto> dataIntegrityViolationHandler(DataIntegrityViolationException e) {
        log.warn("Data integrity conflict");
        CommonErrorDto commonErrorDto = new CommonErrorDto(HttpStatus.CONFLICT.value(), "다른 요청과 겹쳐서 처리하지 못했습니다. 다시 시도해주세요.");
        return new ResponseEntity<>(commonErrorDto, HttpStatus.CONFLICT);
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<CommonErrorDto> exceptionHandler(Exception e) {
        // 예외 메시지/stack trace에 SQL과 개인정보가 포함될 수 있어 종류만 기록한다.
        log.error("Unhandled request failure: {}", e.getClass().getSimpleName());
        CommonErrorDto commonErrorDto = new CommonErrorDto(HttpStatus.INTERNAL_SERVER_ERROR.value(), "요청을 처리하지 못했습니다.");
        return new ResponseEntity<>(commonErrorDto, HttpStatus.INTERNAL_SERVER_ERROR);
    }

}
