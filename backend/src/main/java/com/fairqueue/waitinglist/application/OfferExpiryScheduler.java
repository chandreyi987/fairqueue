package com.fairqueue.waitinglist.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OfferExpiryScheduler {
    private final WaitingListService waitingList;
    public OfferExpiryScheduler(WaitingListService waitingList) { this.waitingList = waitingList; }
    @Scheduled(fixedDelayString = "${fairqueue.waiting-list.expiry-scan-ms:30000}")
    public void expireOffers() { waitingList.expireOffers(); }
}
