package com.chandrashekhar.rest_demo.controller;

import com.chandrashekhar.rest_demo.domain.CashCard;
import com.chandrashekhar.rest_demo.respository.CashCardRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Optional;
import java.security.Principal;

@RestController
@RequestMapping("/cashcards")
public class CashCardController {
    private final CashCardRepository cashCardRepository;

    private CashCardController(CashCardRepository cashCardRepository){
        this.cashCardRepository = cashCardRepository;
    }

    @GetMapping("/{requestedId}")
    public ResponseEntity<CashCard> getCardById(@PathVariable Long requestedId, Principal principal){
        CashCard cashCard = findCashCard(requestedId, principal);
        if(cashCard != null){
            return ResponseEntity.ok(cashCard);
        }else{
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("")
    public ResponseEntity<Void> createCashCard(@RequestBody CashCard newCashCardRequest, UriComponentsBuilder componentsBuilder, Principal principal){
        CashCard cashCardWithOwner = new CashCard(null, newCashCardRequest.amount(),principal.getName());
        CashCard saveCashCard = cashCardRepository.save(cashCardWithOwner);
        URI locationOfNewCashCard = componentsBuilder
                .path("cashcards/{id}")
                .buildAndExpand(saveCashCard.id())
                .toUri();
        return  ResponseEntity.created(locationOfNewCashCard).build();
//        return  ResponseEntity.created(URI.create("/what/should/go/here")).build();
    }

    @GetMapping("")
    public ResponseEntity<Iterable<CashCard>> findAll(Pageable pageable, Principal principal){
        Page<CashCard> page = cashCardRepository.findByOwner(principal.getName(),
                PageRequest.of(
                        pageable.getPageNumber(),
                        pageable.getPageSize(),
                        pageable.getSortOr(Sort.by(Sort.Direction.ASC,"amount"))
                ));
        return ResponseEntity.ok(page.getContent());
    }

    @PutMapping("/{requestedId}")
    public ResponseEntity<Void> putCashCard(@PathVariable Long requestedId, @RequestBody CashCard cashCardUpdate, Principal principal){
        CashCard cashCard = findCashCard(requestedId, principal);
        if(cashCard != null){
            CashCard updatedCasChard = new CashCard(
                    cashCard.id(),
                    cashCardUpdate.amount(),
                    principal.getName()
            );
            cashCardRepository.save(updatedCasChard); // save updated data
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
    private CashCard findCashCard(Long requestId, Principal principal){
        return cashCardRepository.findByIdAndOwner(requestId, principal.getName());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCashCard(@PathVariable Long id, Principal principal){
        if(cashCardRepository.existsByIdAndOwner(id, principal.getName())){
            cashCardRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
