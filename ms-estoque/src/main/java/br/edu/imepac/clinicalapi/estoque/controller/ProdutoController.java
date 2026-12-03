package br.edu.imepac.clinicalapi.estoque.controller;
import br.edu.imepac.clinicalapi.estoque.estoque.Produto; import br.edu.imepac.clinicalapi.estoque.repository.ProdutoRepository; import org.springframework.web.bind.annotation.*; import org.springframework.http.*; import org.springframework.web.server.ResponseStatusException; import java.util.*; import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor @RequestMapping("/api/produtos") public class ProdutoController { private final ProdutoRepository repo; private final br.edu.imepac.clinicalapi.estoque.repository.CategoriaProdutoRepository categorias; private final br.edu.imepac.clinicalapi.estoque.repository.UnidadeMedidaRepository unidades;
private void validar(Produto item){if(item.getCategoriaId()!=null&&!categorias.existsById(item.getCategoriaId()) || item.getUnidadeMedidaId()!=null&&!unidades.existsById(item.getUnidadeMedidaId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Categoria ou unidade inexistente");}

@GetMapping public List<Produto> listar() {return repo.findAll();}
@GetMapping("/{id}") public Produto buscar(@PathVariable UUID id) {return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
@org.springframework.transaction.annotation.Transactional @PostMapping @ResponseStatus(HttpStatus.CREATED) public Produto criar(@jakarta.validation.Valid @RequestBody Produto item) {validar(item); item.setId(null); return repo.save(item);}
@org.springframework.transaction.annotation.Transactional @PutMapping("/{id}") public Produto editar(@PathVariable UUID id,@jakarta.validation.Valid @RequestBody Produto item) {buscar(id); validar(item); item.setId(id); return repo.save(item);}
}
