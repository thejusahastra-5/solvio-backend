package com.solvio.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.solvio.entity.Category;
import com.solvio.repository.CategoryRepository;

/**
 * Ensures the exact 16 SOLVIO categories exist in MySQL without removing
 * or modifying existing category records.
 */
@Component
public class CategoryInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;

    public CategoryInitializer(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public void run(String... args) {
        Map<String, String> categories = new LinkedHashMap<>();
        categories.put("HOME & DOMESTIC", "Connect with independent domestic helpers, cleaners, cooks, caregivers, and home-upkeep specialists.");
        categories.put("REPAIRS & MAINTENANCE", "Skilled technicians for electrical, plumbing, carpentry, appliance, computer, and vehicle repairs.");
        categories.put("WATER, ELECTRICITY & RESOURCES", "Essential utility suppliers for drinking water, tankers, backup generators, inverters, pumps, and solar power.");
        categories.put("EVENTS, WEDDINGS & FUNCTIONS", "Coordinate catering, decoration, photography, venues, sound, tents, and bridal styling in one place.");
        categories.put("FOOD & GROCERY", "Local grocery stores, fresh produce, dairy, bakeries, homemade meals, and daily tiffin providers.");
        categories.put("TRANSPORT & TRAVEL", "Local cabs, autos, self-drive rentals, goods carriers, packers and movers, and outstation travel.");
        categories.put("HOUSE RENTALS & ACCOMMODATION", "Direct discovery for rental houses, flats, hostels, PGs, student rooms, guest houses, and roommates.");
        categories.put("EDUCATION & CAREER", "Academic tutors, exam coaching, language classes, coding instruction, and career readiness mentors.");
        categories.put("HEALTH & PERSONAL CARE", "Fitness coaches, yoga instructors, physiotherapists, wellness practitioners, and grooming specialists.");
        categories.put("AGRICULTURE & RURAL", "Seeds, fertilizers, tractor & farm equipment rentals, irrigation supplies, labour, and crop transport.");
        categories.put("BUY, SELL & EXCHANGE", "Local peer-to-peer marketplace for pre-owned electronics, furniture, vehicles, books, and household goods.");
        categories.put("RENTAL MARKETPLACE", "Rent furniture, appliances, tools, cameras, laptops, projectors, event gear, and construction equipment.");
        categories.put("LOCAL SHOPS & BUSINESS DIRECTORY", "Discover neighborhood retail stores, medical shops, hardware suppliers, eateries, and local businesses.");
        categories.put("PROFESSIONAL & BUSINESS", "Independent accountants, designers, developers, consultants, legal advisors, marketers, and writers.");
        categories.put("EMERGENCY & URGENT ASSISTANCE", "Priority coordination for urgent plumbing leaks, power faults, vehicle breakdowns, water, and locks.");
        categories.put("HOME SERVICES", "Dedicated household support for routine cleaning, cooking, kitchen & bathroom care, and upkeep.");

        categories.forEach((name, description) -> {
            if (!categoryRepository.existsByCategoryName(name)) {
                Category category = new Category();
                category.setCategoryName(name);
                category.setDescription(description);
                categoryRepository.save(category);
            }
        });
    }
}
