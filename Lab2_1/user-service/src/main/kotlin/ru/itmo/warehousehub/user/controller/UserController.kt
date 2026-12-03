package ru.itmo.warehousehub.user.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpHeaders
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
import ru.itmo.warehousehub.user.dto.PageResponse
import ru.itmo.warehousehub.user.dto.UserRequest
import ru.itmo.warehousehub.user.dto.UserResponse
import ru.itmo.warehousehub.user.service.UserService
import java.net.URI

@RestController
@RequestMapping("/api/users")
@Validated
class UserController(private val userService: UserService) {

    /** Paginated list with total count in the X-Total-Count header. */
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<UserResponse>> {
        val result = userService.getAll(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(PageResponse(result.content, result.number, result.size, result.hasNext()))
    }

    /** Infinite scroll: no total count is returned at all. */
    @GetMapping("/scroll")
    fun scroll(
        @RequestParam(defaultValue = "0") after: Long,
        @RequestParam(defaultValue = "20") limit: Int
    ): ResponseEntity<List<UserResponse>> {
        val items = userService.findScroll(after, limit)
        val headers = HttpHeaders().apply {
            items.lastOrNull()?.id?.let { add("X-Next-After", it.toString()) }
        }
        return ResponseEntity.ok().headers(headers).body(items)
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<UserResponse> =
        ResponseEntity.ok(userService.getById(id))

    @PostMapping
    fun create(@Valid @RequestBody request: UserRequest): ResponseEntity<UserResponse> {
        val created = userService.create(request)
        return ResponseEntity.created(URI.create("/api/users/${created.id}")).body(created)
    }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: UserRequest): ResponseEntity<UserResponse> =
        ResponseEntity.ok(userService.update(id, request))

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        userService.delete(id)
        return ResponseEntity.noContent().build()
    }
}
