package com.prosilion.superconductor.base.service.request.subscriber;

import com.prosilion.nostr.event.EventIF;
import com.prosilion.superconductor.base.cache.CacheServiceIF;
import com.prosilion.superconductor.base.service.request.pubsub.AddNostrEvent;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class NotifierService {
  private final SubscriberNotifierService subscriberNotifierService;
  private final CacheServiceIF cacheServiceIF;

  @Autowired
  public NotifierService(
     @NonNull SubscriberNotifierService subscriberNotifierService,
     @NonNull CacheServiceIF cacheServiceIF) {
    this.subscriberNotifierService = subscriberNotifierService;
    this.cacheServiceIF = cacheServiceIF;
  }

  public void nostrEventHandler(@NonNull AddNostrEvent addNostrEvent) {
    subscriberNotifierService.nostrEventHandler(addNostrEvent);
  }

  public void subscriptionEventHandler(@NonNull Long subscriberSessionHash) {
    cacheServiceIF.getAll()
       .stream()
       .map(EventIF::asGenericEventRecord).toList().forEach(event ->
          subscriberNotifierService.newSubscriptionHandler(subscriberSessionHash, new AddNostrEvent(event)));

    subscriberNotifierService.broadcastEose(subscriberSessionHash);
  }
}
