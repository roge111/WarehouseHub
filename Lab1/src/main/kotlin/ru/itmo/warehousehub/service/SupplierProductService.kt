package ru.itmo.warehousehub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import ru.itmo.warehousehub.dto.SupplierProductRequest
import ru.itmo.warehousehub.dto.SupplierProductResponse
import ru.itmo.warehousehub.entity.SupplierProduct
import ru.itmo.warehousehub.exception.BadRequestException
import ru.itmo.warehousehub.exception.NotFoundException
import ru.itmo.warehousehub.repository.ProductRepository
import ru.itmo.warehousehub.repository.SupplierProductRepository
import ru.itmo.warehousehub.repository.SupplierRepository

@Service
class SupplierProductService(
    private val supplierProductRepository: SupplierProductRepository,
    private val supplierRepository: SupplierRepository,
    private val productRepository: ProductRepository
) {
    fun getAllSupplierProducts(pageable: Pageable): Page<SupplierProductResponse> =
        supplierProductRepository.findAll(pageable).map { it.toResponse() }

    fun getSupplierProduct(id: Long): SupplierProductResponse =
        findEntity(id).toResponse()

    fun createSupplierProduct(request: SupplierProductRequest): SupplierProductResponse {
        val entity = SupplierProduct()
        applyRequest(entity, request)
        return supplierProductRepository.save(entity).toResponse()
    }

    fun updateSupplierProduct(id: Long, request: SupplierProductRequest): SupplierProductResponse {
        val entity = findEntity(id)
        applyRequest(entity, request)
        return supplierProductRepository.save(entity).toResponse()
    }

    fun updateSupplyPrice(id: Long, supplyPrice: java.math.BigDecimal): SupplierProductResponse {
        val entity = findEntity(id)
        entity.supplyPrice = supplyPrice
        return supplierProductRepository.save(entity).toResponse()
    }

    fun deleteSupplierProduct(id: Long) {
        supplierProductRepository.delete(findEntity(id))
    }

    // Разрешаем ссылки: клиент присылает только ID, сервис сам находит поставщика и товар
    private fun applyRequest(entity: SupplierProduct, request: SupplierProductRequest) {
        val supplierId = request.supplierId
            ?: throw BadRequestException("Не указан поставщик (supplierId)")
        val productId = request.productId
            ?: throw BadRequestException("Не указан товар (productId)")
        val supplier = supplierRepository.findById(supplierId).orElseThrow {
            NotFoundException("Поставщик с ID $supplierId не найден")
        }
        val product = productRepository.findById(productId).orElseThrow {
            NotFoundException("Товар с ID $productId не найден")
        }
        entity.supplier = supplier
        entity.product = product
        entity.supplyPrice = request.supplyPrice
            ?: throw BadRequestException("Не указана цена поставки (supplyPrice)")
        entity.leadTimeDays = request.leadTimeDays ?: 0
    }

    private fun findEntity(id: Long): SupplierProduct =
        supplierProductRepository.findById(id).orElseThrow {
            NotFoundException("Связь поставщика и товара с ID $id не найдена")
        }

    private fun SupplierProduct.toResponse() = SupplierProductResponse(
        id = id,
        supplierId = supplier.id,
        productId = product.id,
        supplyPrice = supplyPrice,
        leadTimeDays = leadTimeDays
    )
}
