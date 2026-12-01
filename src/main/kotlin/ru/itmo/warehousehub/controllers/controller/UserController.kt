package ru.itmo.warehousehub.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import ru.itmo.warehousehub.api.PageResponse
import ru.itmo.warehousehub.dto.UserRequest
import ru.itmo.warehousehub.dto.UserResponse
import ru.itmo.warehousehub.mapper.toEntity
import ru.itmo.warehousehub.mapper.toResponse
import ru.itmo.warehousehub.service.UserService
import java.net.URI

@RestController
@RequestMapping("/api/users")
@Validated
class UserController(
    private val userService: UserService
) {
    // findAll: пагинация, максимум 50 записей, общее количество — в заголовке X-Total-Count
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<UserResponse>> {
        val result = userService.getAll(PageRequest.of(page, size, Sort.by("id")))
        val body = PageResponse(
            content = result.content.map { it.toResponse() },
            page = result.number,
            size = result.size,
            hasNext = result.hasNext()
        )
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(body)
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<UserResponse> =
        ResponseEntity.ok(userService.getById(id).toResponse())

    @PostMapping
    fun create(@Valid @RequestBody request: UserRequest): ResponseEntity<UserResponse> {
        val created = userService.create(request.toEntity())
        val location = URI.create("/api/users/${created.id}")
        return ResponseEntity.created(location).body(created.toResponse()) // 201
    }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: UserRequest): ResponseEntity<UserResponse> =
        ResponseEntity.ok(userService.update(id, request.toEntity()).toResponse())

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        userService.delete(id)
        return ResponseEntity.noContent().build() // 204
    }
}
