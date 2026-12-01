package ru.itmo.warehousehub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import ru.itmo.warehousehub.entity.User
import ru.itmo.warehousehub.exception.BadRequestException
import ru.itmo.warehousehub.exception.NotFoundException
import ru.itmo.warehousehub.repository.UserRepository

@Service
class UserService(
    private val userRepository: UserRepository
) {
    fun getAll(pageable: Pageable): Page<User> = userRepository.findAll(pageable)

    fun getById(id: Long): User = userRepository.findById(id).orElseThrow {
        NotFoundException("Пользователь с ID $id не найден")
    }

    fun create(user: User): User {
        if (user.id != null) {
            throw BadRequestException("При создании пользователя ID должен быть null")
        }
        return userRepository.save(user)
    }

    fun update(id: Long, updated: User): User {
        val existing = getById(id)
        existing.fullName = updated.fullName
        existing.role = updated.role
        return userRepository.save(existing)
    }

    fun updateRole(id: Long, newRole: String): User {
        val user = getById(id)
        user.role = newRole
        return userRepository.save(user)
    }

    fun delete(id: Long) {
        val user = getById(id)
        userRepository.delete(user)
    }
}
