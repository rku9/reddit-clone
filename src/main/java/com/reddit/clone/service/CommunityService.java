package com.reddit.clone.service;

import com.reddit.clone.dto.CommunityDto;
import com.reddit.clone.entity.Community;
import com.reddit.clone.entity.User;
import com.reddit.clone.exception.CommunityNotFoundException;
import com.reddit.clone.exception.RedditCloneException;
import com.reddit.clone.mapper.CommunityMapper;
import com.reddit.clone.repository.CommunityRepository;
import com.reddit.clone.service.auth.AuthService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@AllArgsConstructor
@Slf4j
@Transactional
public class CommunityService {

    private final CommunityRepository communityRepository;
    private final CommunityMapper communityMapper;
    private final AuthService authService; // Will be added later

    @CacheEvict(value = {"communityCache", "allCommunitiesCache", "searchCommunitiesCache", "userCache"}, allEntries = true)
    public CommunityDto save(CommunityDto communityDto) {
        if (communityRepository.existsByName(communityDto.getName())) {
            throw new RedditCloneException("Community with name " + communityDto.getName() + " already exists");
        }

        Community community = communityMapper.mapDtoToEntity(communityDto);
         community.setCreator(authService.getCurrentUser()); // Will be added later

        Community savedCommunity = communityRepository.save(community);
        communityDto.setId(savedCommunity.getId());

        log.info("Community created: {}", savedCommunity.getName());
        return communityDto;
    }

    @Cacheable(value = "allCommunitiesCache")
    @Transactional(readOnly = true)
    public List<CommunityDto> getAllCommunities() {
        return communityRepository.findAll()
                .stream()
                .map(communityMapper::mapEntityToDto)
                .toList();
    }

    @Cacheable(value = "allCommunitiesCache", key = "#pageable.pageNumber + '-' + #pageable.pageSize")
    @Transactional(readOnly = true)
    public Page<CommunityDto> getAllCommunities(Pageable pageable) {
        return communityRepository.findAll(pageable)
                .map(communityMapper::mapEntityToDto);
    }

    @Cacheable(value = "communityCache", key = "#id")
    @Transactional(readOnly = true)
    public CommunityDto getCommunityById(Long id) {
        Community community = communityRepository.findById(id)
                .orElseThrow(() -> new CommunityNotFoundException("Community not found with ID: " + id));
        return communityMapper.mapEntityToDto(community);
    }

    @CacheEvict(value = {"communityCache", "allCommunitiesCache", "searchCommunitiesCache", "userCache"}, allEntries = true)
    public CommunityDto updateCommunity(Long id, CommunityDto communityDto) {
        Community community = communityRepository.findById(id)
                .orElseThrow(() -> new CommunityNotFoundException("Community not found with ID: " + id));

        community.setDescription(communityDto.getDescription());
        community.setType(communityDto.getType());

        Community updatedCommunity = communityRepository.save(community);
        return communityMapper.mapEntityToDto(updatedCommunity);
    }

    @CacheEvict(value = {"communityCache", "allCommunitiesCache", "searchCommunitiesCache", "userCache"}, allEntries = true)
    public void deleteCommunity(Long id) {
        if (!communityRepository.existsById(id)) {
            throw new CommunityNotFoundException("Community not found with ID: " + id);
        }
        communityRepository.deleteById(id);
        log.info("Community deleted with ID: {}", id);
    }

    @Cacheable(value = "searchCommunitiesCache", key = "#keyword + '-' + #pageable.pageNumber + '-' + #pageable.pageSize")
    @Transactional(readOnly = true)
    public Page<CommunityDto> searchCommunities(String keyword, Pageable pageable) {
        return communityRepository.findByKeyword(keyword, pageable)
                .map(communityMapper::mapEntityToDto);
    }
}
