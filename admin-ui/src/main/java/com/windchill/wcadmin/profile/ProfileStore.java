package com.windchill.wcadmin.profile;

import java.util.*;

public interface ProfileStore {
    List<ProfileDocument> findAll();
    Optional<ProfileDocument> findById(String id);
    ProfileDocument create(ProfileDraft d);
    ProfileDocument update(String id, ProfileDraft d, long expectedModified);
    ProfileDocument duplicate(String id, String newId);
    void archive(String id);
}
