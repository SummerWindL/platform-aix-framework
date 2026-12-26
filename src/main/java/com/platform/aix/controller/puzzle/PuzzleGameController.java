package com.platform.aix.controller.puzzle;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.platform.aix.common.annotation.Access;
import com.platform.aix.common.datacommon.db.domain.PuzzleHistory;
import com.platform.aix.common.datacommon.db.service.PuzzleHistoryService;
import com.platform.aix.common.response.APIResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author fuyanliang
 * @version V1.0.0
 * @date 2025年03月07日 20:25
 */
@RestController
@RequestMapping("/api/puzzle")
@Access()
@Tag(name = "拼图游戏记录", description = "拼图游戏历史记录管理")
public class PuzzleGameController {

    @Autowired
    private PuzzleHistoryService puzzleHistoryService;

    @Operation(summary = "查询拼图历史记录")
    @GetMapping("history")
    @ResponseBody
    public APIResponse getPuzzleHistory(){
        List<PuzzleHistory> puzzleHistories = puzzleHistoryService.queryAll();
        return new APIResponse(puzzleHistories);
    }

    @Operation(summary = "保存拼图历史记录")
    @PostMapping("savehistory")
    @ResponseBody
    public APIResponse savePuzzleHistory(@RequestBody  PuzzleHistory puzzleHistory){
        return new APIResponse(puzzleHistoryService.savePuzzleHistoryReturnEntity(puzzleHistory));
    }

    @Operation(summary = "清空拼图历史记录")
    @PostMapping
    @ResponseBody
    public APIResponse clearHistory(){
        return new APIResponse(puzzleHistoryService.deleteAll());
    }
    @Operation(summary = "按 ID 删除拼图历史记录")
    @DeleteMapping("/history/{id}")
    public APIResponse deleteHistory(@PathVariable Integer id) {
        return new APIResponse( puzzleHistoryService.deleteHistory(id));
    }
}
