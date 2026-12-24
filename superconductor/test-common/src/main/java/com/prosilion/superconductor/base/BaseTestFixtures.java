package com.prosilion.superconductor.base;

import com.prosilion.nostr.event.internal.Relay;
import com.prosilion.nostr.tag.IdentifierTag;
import com.prosilion.nostr.user.Identity;
import lombok.NonNull;

public abstract class BaseTestFixtures {
  public static final Relay relay = new Relay("ws://localhost:5555");

  public static final String TEST_UNIT_REPUTATION_UUID = "BADGE_DEFN_UNIT_REP";
  public static final String AWARD_UNIT_UPVOTE_UUID = "BDG_DEF_UNIT_UP";
  public static final String AWARD_UNIT_DOWNVOTE_UUID = "BDG_DEF_UNIT_DOWN";
  public static final String FORMULA_PLUS_ONE_UUID = "FORMULA_PLUS_ONE";
  public static final String FORMULA_MINUS_ONE_UUID = "FORMULA_MINUS_ONE";
  public static final String PLUS_ONE_FORMULA = "+1";
  public static final String MINUS_ONE_FORMULA = "-1";
  public static final IdentifierTag reputationIdentifierTag = new IdentifierTag(TEST_UNIT_REPUTATION_UUID);
  public static final IdentifierTag upvoteIdentifierTag = new IdentifierTag(AWARD_UNIT_UPVOTE_UUID);
  public static final IdentifierTag downvoteIdentifierTag = new IdentifierTag(AWARD_UNIT_DOWNVOTE_UUID);
  public static final IdentifierTag formulaPlusOneIdentifierTag = new IdentifierTag(FORMULA_PLUS_ONE_UUID);
  public static final IdentifierTag formulaMinusOneIdentifierTag = new IdentifierTag(FORMULA_MINUS_ONE_UUID);
  public static final Identity submitter =
//     Identity.generateRandomIdentity();
     Identity.create("aaa4585483196998204846989544737603523651520600328805626488477202");
  public static final Identity upvoteDefnCreator =
//     Identity.generateRandomIdentity();
     Identity.create("bbb4585483196998204846989544737603523651520600328805626488477202");
  public static final Identity recipient =
//     Identity.generateRandomIdentity();
     Identity.create("ccc4585483196998204846989544737603523651520600328805626488477202");
  public static final Identity formulaCreator =
//     Identity.generateRandomIdentity();
     Identity.create("ddd4585483196998204846989544737603523651520600328805626488477202");
  public static final Identity repDefnCreator =
//     Identity.generateRandomIdentity();
     Identity.create("eee4585483196998204846989544737603523651520600328805626488477202");
  public static final Identity aImgIdentity =
     Identity.create("2684585483196998204846989544737603523651520600328805626488477202");

// *********************
// variants of above


  public static final String TEST_UNIT_REPUTATION_DIFFERENT = "BADGE_DIFFERENT_DEFN_UNIT_REP";
  public static final String AWARD_UNIT_UPVOTE_DIFFERENT = "BDG_DIFFERENT_DEF_UNIT_UP";
  public static final String FORMULA_UNIT_UPVOTE_DIFFERENT = "FORMULA_DIFFERENT_UNIT_UPVOTE";
  public static final String PLUS_TEN_FORMULA = "+10";

  public static final IdentifierTag reputationIdentifierTagDifferent = new IdentifierTag(TEST_UNIT_REPUTATION_DIFFERENT);
  public static final IdentifierTag upvoteIdentifierTagDifferent = new IdentifierTag(AWARD_UNIT_UPVOTE_DIFFERENT);
  public static final IdentifierTag formulaUpvoteIdentifierTagDifferent = new IdentifierTag(FORMULA_UNIT_UPVOTE_DIFFERENT);

  public static final Identity submitterDifferent =
//     Identity.generateRandomIdentity();
     Identity.create("aaa4585483196998204846989544737603523651520600328805626488477202");
  public static final Identity upvoteDefnCreatorDifferent =
//     Identity.generateRandomIdentity();
     Identity.create("bbb4585483196998204846989544737603523651520600328805626488477203");
  public static final Identity recipientDifferent =
//     Identity.generateRandomIdentity();
     Identity.create("ccc4585483196998204846989544737603523651520600328805626488477203");
  public static final Identity formulaCreatorDifferent =
//     Identity.generateRandomIdentity();
     Identity.create("ddd4585483196998204846989544737603523651520600328805626488477203");
  public static final Identity repDefnCreatorDifferent =
//     Identity.generateRandomIdentity();
     Identity.create("eee4585483196998204846989544737603523651520600328805626488477203");

  public final Identity superconductorInstanceIdentity;

  public BaseTestFixtures(@NonNull Identity superconductorInstanceIdentity) {
    this.superconductorInstanceIdentity = superconductorInstanceIdentity;
  }
}
