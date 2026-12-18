package com.sprint.mission.discodeit.core.common.assembler;

import java.util.List;

/**
 * 엔티티를 응답용 Result로 조립한다.
 * <p>
 * Result 생성에 다른 포트의 추가 조회가 필요한 경우에 사용하며,
 * 구현체는 {@link #toResults(List)}에서 추가 조회를 일괄로 수행해야 한다.
 * 반환 리스트의 순서는 입력 리스트의 순서와 같다.
 *
 * @param <E> 엔티티 타입
 * @param <R> Result 타입
 */
public interface ResultAssembler<E, R> {
    List<R> toResults(List<E> entities);

    default R toResult(E entity) {
        return toResults(List.of(entity)).getFirst();
    }
}
