package br.edu.imepac.clinicalapi.estoque.controller;
import br.edu.imepac.clinicalapi.estoque.estoque.ItemCompra; import br.edu.imepac.clinicalapi.estoque.repository.ItemCompraRepository; import org.springframework.web.bind.annotation.*; import org.springframework.http.*; import org.springframework.web.server.ResponseStatusException; import java.util.*; import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor @RequestMapping("/api/itens-compra") public class ItemCompraController { private final ItemCompraRepository repo; private final br.edu.imepac.clinicalapi.estoque.repository.CompraRepository compras; private final br.edu.imepac.clinicalapi.estoque.repository.ProdutoRepository produtos;
private void validar(ItemCompra item){if(!"ABERTA".equals(compras.lockId(item.getCompraId()).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Compra inexistente")).getStatus()) || !produtos.findById(item.getProdutoId()).map(p->Boolean.TRUE.equals(p.getAtivo())).orElse(false)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Compra fechada ou produto indisponível");}

@GetMapping public List<ItemCompra> listar() {return repo.findAll();}
@GetMapping("/{id}") public ItemCompra buscar(@PathVariable UUID id) {return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
@org.springframework.transaction.annotation.Transactional @PostMapping @ResponseStatus(HttpStatus.CREATED) public ItemCompra criar(@jakarta.validation.Valid @RequestBody ItemCompra item) {validar(item); item.setId(null); return repo.save(item);}
@org.springframework.transaction.annotation.Transactional @PutMapping("/{id}") public ItemCompra editar(@PathVariable UUID id,@jakarta.validation.Valid @RequestBody ItemCompra item) {if(!buscar(id).getCompraId().equals(item.getCompraId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Não é possível trocar a compra do item"); validar(item); item.setId(id); return repo.save(item);}
}
