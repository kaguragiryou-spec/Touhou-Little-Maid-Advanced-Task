package com.github.kaguriyou.arestock.compat;

import com.github.kaguriyou.arestock.data.RestockTaskData;
import com.github.kaguriyou.arestock.task.ARestockTask;
import com.github.tartaricacid.touhoulittlemaid.api.ILittleMaid;
import com.github.tartaricacid.touhoulittlemaid.api.LittleMaidExtension;
import com.github.tartaricacid.touhoulittlemaid.entity.data.TaskDataRegister;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;

@LittleMaidExtension
public final class TouhouLittleMaidCompat implements ILittleMaid {
    @Override
    public void registerTaskData(TaskDataRegister register) {
        RestockTaskData.register(register);
    }

    @Override
    public void addMaidTask(TaskManager manager) {
        manager.add(new ARestockTask());
    }
}
