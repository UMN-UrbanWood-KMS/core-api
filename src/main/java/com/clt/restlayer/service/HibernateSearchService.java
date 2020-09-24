package com.clt.restlayer.service;

import com.clt.restlayer.model.KnowledgeBase;
import org.apache.lucene.search.Sort;
import org.apache.lucene.search.SortField;
import org.hibernate.search.jpa.FullTextQuery;
import org.hibernate.search.jpa.Search;
import org.hibernate.search.query.dsl.QueryBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.hibernate.search.jpa.FullTextEntityManager;

import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.transaction.Transactional;
import java.util.List;

@Service
public class HibernateSearchService {

    @Autowired
    private final EntityManager entityManager;

    @Autowired
    public HibernateSearchService(EntityManager entityManager) {
        super();
        this.entityManager = entityManager;
    }

    public void initializeHibernateSearch(){
        try{
            FullTextEntityManager fullTextEntityManager = Search.getFullTextEntityManager(entityManager);
            fullTextEntityManager.createIndexer().
                    batchSizeToLoadObjects(1000).  // Experimental settings to improve load time
                    threadsToLoadObjects(4).       //  ""
                    startAndWait();

        }catch(InterruptedException e){
            e. printStackTrace();
        }
    }

    @Transactional
    public Page sentenceSearch (String searchTerm, String category, String linkType, Pageable pageable){

        FullTextEntityManager fullTextEntityManager = Search.getFullTextEntityManager(entityManager);
        QueryBuilder qb = fullTextEntityManager.getSearchFactory().buildQueryBuilder().forEntity(KnowledgeBase.class).get();

        org.apache.lucene.search.Query keywordQuery = qb.range().onField("keywordCount").above(0).excludeLimit().createQuery();

        org.apache.lucene.search.Query goLiveQuery = qb.keyword().onField("goLive").matching(true).createQuery();

        org.apache.lucene.search.Query categoryQuery  = !category.equals("all") ? qb.keyword().onField("category").matching(category).createQuery() : keywordQuery;
        org.apache.lucene.search.Query linkTypeQuery  = !linkType.equals("all") ? qb.keyword().onField("linkType").matching(linkType).createQuery() : keywordQuery;


        org.apache.lucene.search.Query luceneQuery = qb.phrase().onField("linkTitle").andField("synopsis").andField("authors").andField("category")
                .sentence(searchTerm).createQuery();

        org.apache.lucene.search.Query booleanQuery = qb.bool()
                .must(keywordQuery)
                .must(goLiveQuery)
                .must(categoryQuery)
                .must(linkTypeQuery)
                .must(luceneQuery).createQuery();

        javax.persistence.Query jpaQuery = fullTextEntityManager.createFullTextQuery(booleanQuery, KnowledgeBase.class);


        int startIndex = pageable.getOffset();
        int pageSize = pageable.getPageSize();
        int total =  jpaQuery.getResultList().size();
        jpaQuery.setFirstResult(startIndex);
        jpaQuery.setMaxResults(pageSize);

        SortField lastExploredSortField = new SortField("lastExplored", SortField.Type.INT, true);

        if(pageable.getSort()!=null){
            for(org.springframework.data.domain.Sort.Order sort : pageable.getSort()){
                SortField yearSortField = new SortField(sort.getProperty(), SortField.Type.STRING,    sort.getDirection().isDescending());
                ((FullTextQuery) jpaQuery).setSort(new Sort(yearSortField, lastExploredSortField));
                break;
            }
        }else{
            ((FullTextQuery) jpaQuery).setSort(new Sort(lastExploredSortField));
        }

        List<KnowledgeBase> knowledgeBaseList = null;
        try{
            knowledgeBaseList = jpaQuery.getResultList();
        }catch(NoResultException e){
            // Didn't find anything
        }

        return new PageImpl(knowledgeBaseList, pageable, total);

        //Executing the Search
     /*   List<KnowledgeBase> knowledgeBaseList = null;
        try{
            knowledgeBaseList = jpaQuery.getResultList();
        }catch(NoResultException e){
            // Didn't find anything
        }
        Iterator<KnowledgeBase> iterator = knowledgeBaseList.iterator();
        while(iterator.hasNext()){
            KnowledgeBase link = iterator.next();
            if(link.getKeywordCount()==0 || link.getSynopsis() == null || link.getgoLive() == false){
                iterator.remove();
            }else if (!link.getCategory().equals(category) && !category.equals("all")){
                iterator.remove();
            }else if(!link.getLinkType().equals(linkType) && !linkType.equals("all")){
                iterator.remove();
            }
        }*/



        //return knowledgeBaseList;
    }
}
