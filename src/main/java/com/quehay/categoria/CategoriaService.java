package com.quehay.categoria;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quehay.categoria.dto.CategoriaResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriaService {

	private final CategoriaRepository categorias;

	public List<CategoriaResponse> listar() {
		return categorias.findAllByOrderByIdAsc().stream().map(CategoriaResponse::de).toList();
	}
}
