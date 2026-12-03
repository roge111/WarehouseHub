package ru.itmo.warehousehub.user.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.itmo.warehousehub.user.dto.UserRequest
import ru.itmo.warehousehub.user.dto.UserResponse
import ru.itmo.warehousehub.user.entity.User
import ru.itmo.warehousehub.user.exception.BadRequestException
import ru.itmo.warehousehub.user.exception.NotFoundException
import ru.itmo.warehousehub.user.repository.UserRepository

@Service
class UserService(private val userRepository: UserRepository) {

    fun getAll(pageable: Pageable): Page<UserResponse> =
        userRepository.findAll(pageable).map { it.toResponse() }

    fun getById(id: Long): UserResponse = findEntity(id).toResponse()

    @Transactional
    fun create(request: UserRequest): UserResponse {
        val email = request.email ?: throw BadRequestException("Email обязателен")
        if (userRepository.findByEmail(email) != null) {
            throw BadRequestException("Пользователь с email $email уже существует")
        }
        val user = User()
        user.email = email
        user.fullName = request.fullName
        user.passwordHash = request.passwordHash
        user.role = request.role ?: ru.itmo.warehousehub.user.entity.UserRole.CUSTOMER
        return userRepository.save(user).toResponse()
    }

    @Transactional
    fun update(id: Long, request: UserRequest): UserResponse {
        val user = findEntity(id)
        request.email?.let { user.email = it }
        request.fullName?.let { user.fullName = it }
        request.passwordHash?.let { user.passwordHash = it }
        request.role?.let { user.role = it }
        return userRepository.save(user).toResponse()
    }

    @Transactional
    fun delete(id: Long) {
        userRepository.delete(findEntity(id))
    }

    @Transactional(readOnly = true)
    fun findScroll(afterId: Long, limit: Int): List<UserResponse> {
        val safeLimit = limit.coerceIn(1, 50)
        val page = PageRequest.of(0, safeLimit)
        val users = if (afterId <= 0) userRepository.findAllByOrderByIdAsc(page)
        else userRepository.findByIdGreaterThanOrderByIdAsc(afterId, page)
        return users.map { it.toResponse() }
    }

    private fun findEntity(id: Long): User =
        userRepository.findById(id).orElseThrow { NotFoundException("Пользователь с ID $id не найден") }

    private fun User.toResponse() = UserResponse(id, email, fullName, role, createdAt)
}
