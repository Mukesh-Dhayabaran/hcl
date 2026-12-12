package com.example.springbootfundamentals.controller;

import com.example.springbootfundamentals.model.FeatureStatus;
import com.example.springbootfundamentals.model.Greeting;
import com.example.springbootfundamentals.service.DemoFeature;
import com.example.springbootfundamentals.service.GreetingService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class GreetingController {

    private final GreetingService greetingService;
    private final ObjectProvider<DemoFeature> demoFeatureProvider;

    public GreetingController(
            GreetingService greetingService,
            ObjectProvider<DemoFeature> demoFeatureProvider) {
        this.greetingService = greetingService;
        this.demoFeatureProvider = demoFeatureProvider;
    }

    @GetMapping("/greetings")
    public Greeting greeting(@RequestParam(defaultValue = "world") String name) {
        return greetingService.greet(name);
    }

    @GetMapping("/feature")
    public FeatureStatus featureStatus() {
        DemoFeature demoFeature = demoFeatureProvider.getIfAvailable();
        if (demoFeature == null) {
            return new FeatureStatus(false, "Conditional feature is disabled");
        }
        return new FeatureStatus(true, demoFeature.description());
    }
}
