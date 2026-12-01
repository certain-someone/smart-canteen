package com.smartcanteen.service;

import com.smartcanteen.dto.MenuDtos.*;
import com.smartcanteen.entity.FoodItem;
import com.smartcanteen.exception.ResourceNotFoundException;
import com.smartcanteen.repository.FoodItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MenuService {

    private final FoodItemRepository foodItemRepository;

    public MenuService(FoodItemRepository foodItemRepository) {
        this.foodItemRepository = foodItemRepository;
    }

    @Transactional(readOnly = true)
    public List<FoodItemResponse> getActiveMenu() {
        return foodItemRepository.findByActiveTrueOrderByCategoryAscNameAsc()
                .stream()
                .map(MenuService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FoodItemResponse> getAllMenuForAdmin() {
        return foodItemRepository.findAllByOrderByActiveDescNameAsc()
                .stream()
                .map(MenuService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FoodItemResponse getMenuItem(Long id) {
        FoodItem item = foodItemRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food item not found"));
        return toResponse(item);
    }

    @Transactional
    public FoodItemResponse createItem(FoodItemRequest request) {
        FoodItem item = new FoodItem();
        item.setName(request.name().trim());
        item.setDescription(request.description() != null ? request.description().trim() : null);
        item.setCategory(request.category() != null && !request.category().isBlank()
                ? request.category().trim()
                : "General");
        item.setPrice(request.price());
        item.setAvailable(request.available() == null || request.available());
        item.setCompulsoryPayment(Boolean.TRUE.equals(request.compulsoryPayment()));
        item.setActive(true);
        return toResponse(foodItemRepository.save(item));
    }

    @Transactional
    public FoodItemResponse updateItem(Long id, FoodItemRequest request) {
        FoodItem item = foodItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food item not found"));
        item.setName(request.name().trim());
        item.setDescription(request.description() != null ? request.description().trim() : null);
        item.setCategory(request.category() != null && !request.category().isBlank()
                ? request.category().trim()
                : item.getCategory());
        item.setPrice(request.price());
        if (request.available() != null) {
            item.setAvailable(request.available());
        }
        if (request.compulsoryPayment() != null) {
            item.setCompulsoryPayment(request.compulsoryPayment());
        }
        return toResponse(foodItemRepository.save(item));
    }

    @Transactional
    public FoodItemResponse updateAvailability(Long id, boolean available) {
        FoodItem item = foodItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food item not found"));
        item.setAvailable(available);
        return toResponse(foodItemRepository.save(item));
    }

    @Transactional
    public FoodItemResponse updateCompulsoryPayment(Long id, boolean compulsoryPayment) {
        FoodItem item = foodItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food item not found"));
        item.setCompulsoryPayment(compulsoryPayment);
        return toResponse(foodItemRepository.save(item));
    }

    @Transactional
    public FoodItemResponse deactivateItem(Long id) {
        FoodItem item = foodItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food item not found"));
        item.setActive(false);
        item.setAvailable(false);
        return toResponse(foodItemRepository.save(item));
    }

    @Transactional
    public FoodItemResponse reactivateItem(Long id) {
        FoodItem item = foodItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food item not found"));
        item.setActive(true);
        return toResponse(foodItemRepository.save(item));
    }

    public static FoodItemResponse toResponse(FoodItem item) {
        return new FoodItemResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getCategory(),
                item.getPrice(),
                item.isAvailable(),
                item.isCompulsoryPayment(),
                item.isActive(),
                item.getUpdatedAt()
        );
    }
}
