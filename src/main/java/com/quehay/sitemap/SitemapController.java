package com.quehay.sitemap;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quehay.sitemap.dto.SitemapResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sitemap")
@RequiredArgsConstructor
@Tag(name = "SEO")
public class SitemapController {

	private final SitemapService service;

	@GetMapping
	@Operation(summary = "Slugs indexables con su fecha de última modificación (para sitemap.xml)")
	public SitemapResponse sitemap() {
		return service.generar();
	}
}
