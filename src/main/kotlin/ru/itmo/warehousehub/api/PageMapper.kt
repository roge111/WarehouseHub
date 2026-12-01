package ru.itmo.warehousehub.api

import org.springframework.data.domain.Page

// Превращает Spring Page в наш PageResponse (без total: total уходит в X-Total-Count)
fun <T : Any> Page<T>.toPageResponse(): PageResponse<T> = PageResponse(
    content = content,
    page = number,
    size = size,
    hasNext = hasNext()
)
