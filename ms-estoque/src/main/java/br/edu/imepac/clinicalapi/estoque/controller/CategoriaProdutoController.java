package br.edu.imepac.clinicalapi.estoque.controller;
import br.edu.imepac.clinicalapi.estoque.estoque.CategoriaProduto; import br.edu.imepac.clinicalapi.estoque.repository.CategoriaProdutoRepository; import org.springframework.web.bind.annotation.*; import org.springframework.http.*; import org.springframework.web.server.ResponseStatusException; import java.util.*; import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor @RequestMapping("/api/categorias") public class CategoriaProdutoController { private final CategoriaProdutoRepository repo;
@GetMapping public List<CategoriaProduto> listar() {return repo.findAll();}
@GetMapping("/{id}") public CategoriaProduto buscar(@PathVariable UUID id) {return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
@PostMapping @ResponseStatus(HttpStatus.CREATED) public CategoriaProduto criar(@jakarta.validation.Valid @RequestBody CategoriaProduto item) {item.setId(null); return repo.save(item);}
@PutMapping("/{id}") public CategoriaProduto editar(@PathVariable UUID id,@jakarta.validation.Valid @RequestBody CategoriaProduto item) {buscar(id); item.setId(id); return repo.save(item);}
}
