import clsx from 'clsx';
import { ChevronDown, ChevronRight, X } from 'lucide-react';
import { useMemo, useState } from 'react';

import type { TcmCategoryNode } from '../../api/types';

function findPath(nodes: TcmCategoryNode[], targetId: number): number[] | null {
  for (const node of nodes) {
    if (node.id === targetId) {
      return node.id === null ? [] : [node.id];
    }
    if (node.children && node.children.length > 0 && node.id !== null) {
      const childPath = findPath(node.children, targetId);
      if (childPath) {
        return [node.id, ...childPath];
      }
    }
  }
  return null;
}

function findTitle(nodes: TcmCategoryNode[], targetId: number): string | null {
  for (const node of nodes) {
    if (node.id === targetId) {
      return node.title;
    }
    if (node.children) {
      const found = findTitle(node.children, targetId);
      if (found) {
        return found;
      }
    }
  }
  return null;
}

interface CategoryTreeProps {
  categories: TcmCategoryNode[];
  selectedId: number | null;
  onSelect: (node: TcmCategoryNode) => void;
  onClear: () => void;
}

export function CategoryTree({ categories, selectedId, onSelect, onClear }: CategoryTreeProps) {
  const pendingPath = useMemo<number[]>(
    () => (selectedId === null ? [] : findPath(categories, selectedId) ?? []),
    [categories, selectedId],
  );
  const [openIds, setOpenIds] = useState<Set<number> | null>(null);
  const effectiveOpenIds = openIds ?? new Set<number>(pendingPath);

  const toggle = (node: TcmCategoryNode) => {
    if (node.id === null) {
      return;
    }
    const id = node.id;
    setOpenIds((current) => {
      const next = new Set<number>(current ?? pendingPath);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const selectedTitle = selectedId === null ? null : findTitle(categories, selectedId);

  return (
    <aside className="category-tree" aria-label="中医知识分类">
      <div className="category-tree__head">
        <div>
          <p className="eyebrow">TAXONOMY</p>
          <h2>分类索引</h2>
        </div>
        {selectedId !== null ? (
          <button type="button" className="category-tree__clear" onClick={onClear}>
            <X size={13} aria-hidden="true" />
            清除
          </button>
        ) : null}
      </div>
      {selectedTitle ? <p className="category-tree__current">当前：{selectedTitle}</p> : null}

      <div className="category-tree__scroll">
        {categories.map((channel) => {
          const channelKey = channel.id ?? channel.title;
          const channelOpen = channel.id !== null && effectiveOpenIds.has(channel.id);
          return (
            <div key={channelKey} className="category-tree__group">
              <button
                type="button"
                className="category-tree__toggle"
                aria-expanded={channelOpen}
                onClick={() => toggle(channel)}
              >
                {channelOpen ? (
                  <ChevronDown size={15} aria-hidden="true" />
                ) : (
                  <ChevronRight size={15} aria-hidden="true" />
                )}
                <span>{channel.title}</span>
              </button>
              {channelOpen ? (
                <div className="category-tree__branch">
                  {(channel.children ?? []).map((section) => {
                    const sectionOpen = section.id !== null && effectiveOpenIds.has(section.id);
                    const hasChildren = Boolean(section.children && section.children.length > 0);
                    return (
                      <div key={section.id ?? section.title} className="category-tree__group">
                        <button
                          type="button"
                          className="category-tree__toggle category-tree__toggle--section"
                          aria-expanded={hasChildren ? sectionOpen : undefined}
                          onClick={() => {
                            if (hasChildren) toggle(section);
                            else if (section.id !== null) onSelect(section);
                          }}
                        >
                          {hasChildren ? (
                            sectionOpen ? (
                              <ChevronDown size={13} aria-hidden="true" />
                            ) : (
                              <ChevronRight size={13} aria-hidden="true" />
                            )
                          ) : (
                            <span className="category-tree__leaf-dot" aria-hidden="true" />
                          )}
                          <span>{section.title}</span>
                        </button>
                        {hasChildren && sectionOpen ? (
                          <div className="category-tree__items">
                            {section.children?.map((item) => {
                              const hasProfile = Boolean(item.hasProfile);
                              const isEmpty = item.contentCount === 0 && !hasProfile;
                              const countLabel = isEmpty
                                ? '暂无'
                                : typeof item.contentCount === 'number' && item.contentCount > 0
                                  ? item.contentCount
                                  : hasProfile
                                    ? '档案'
                                    : null;
                              return (
                                <button
                                  type="button"
                                  key={item.id ?? item.title}
                                  className={clsx(
                                    'category-tree__item',
                                    selectedId === item.id && 'is-selected',
                                    isEmpty && 'is-empty',
                                  )}
                                  onClick={() => onSelect(item)}
                                  aria-pressed={selectedId === item.id}
                                  disabled={isEmpty}
                                  title={
                                    isEmpty
                                      ? '暂未收录与该分类直接关联的内容（目录空项）'
                                      : hasProfile
                                        ? '该分类带有一篇可读的分类档案'
                                        : undefined
                                  }
                                >
                                  <span className="category-tree__item-label">{item.title}</span>
                                  {countLabel !== null ? (
                                    <span className="category-tree__item-count">{countLabel}</span>
                                  ) : null}
                                </button>
                              );
                            })}
                          </div>
                        ) : null}
                      </div>
                    );
                  })}
                </div>
              ) : null}
            </div>
          );
        })}
      </div>
      <p className="category-tree__foot">数字是直接命中的内容条数；“档案”表示分类自带人物或简介正文。有内容的分类会自动切到对应来源。</p>
    </aside>
  );
}
