package com.fintrack.service;

import com.fintrack.dto.CategoryRequest;
import com.fintrack.entity.*;
import com.fintrack.exception.*;
import com.fintrack.repository.CategoryRepository;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class CategoryService {
    private final CategoryRepository repo;
    private final AuditService audit;
    public CategoryService(CategoryRepository repo,AuditService audit) {this.repo=repo;this.audit=audit;}
    public List<Category> list(Long owner,TransactionType type) {return repo.accessible(owner,type);}
    public List<Category> all(Long owner) {return repo.allAccessible(owner);}
    @Transactional
    public Category create(Client client,@Valid CategoryRequest request) {
        String name=request.name().trim();
        duplicate(client.getId(),name,request.transactionType(),null);
        Category category=repo.save(new Category(name,request.transactionType(),client));
        audit.record(client.getId(),"CREATED","Category",category.getId());
        return category;
    }
    private void duplicate(Long owner,String name,TransactionType type,Long excluded) {
        if(repo.allAccessible(owner).stream().anyMatch(c -> c.getName().equalsIgnoreCase(name) &&
                c.getTransactionType()==type && !c.getId().equals(excluded)))
            throw new ConflictException("Category name already exists for this type");
    }
    public Category require(Long id,Long owner,TransactionType type) {
        Category category=repo.accessibleById(id,owner).orElseThrow(() -> new ForbiddenException("Category is unavailable"));
        if(category.getTransactionType()!=type) throw new IllegalArgumentException("Select a category matching the transaction type");
        return category;
    }
    @Transactional
    public void rename(Long owner,Long id,@Valid CategoryRequest request) {
        Category category=owned(owner,id);
        if(category.getTransactionType()!=request.transactionType()) throw new IllegalArgumentException("Category type cannot change");
        duplicate(owner,request.name().trim(),category.getTransactionType(),id);
        category.rename(request.name().trim());
        audit.record(owner,"RENAMED","Category",id);
    }
    private Category owned(Long owner,Long id) {
        return repo.findByIdAndOwnerId(id,owner).orElseThrow(() -> new ForbiddenException("Category cannot be modified"));
    }
    @Transactional public void deactivate(Long owner,Long id) {owned(owner,id).deactivate();audit.record(owner,"DEACTIVATED","Category",id);}
    @Transactional public void activate(Long owner,Long id) {owned(owner,id).activate();audit.record(owner,"ACTIVATED","Category",id);}
}
