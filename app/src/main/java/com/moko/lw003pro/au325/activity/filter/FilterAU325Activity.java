package com.moko.lw003pro.au325.activity.filter;


import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.moko.ble.lib.MokoConstants;
import com.moko.ble.lib.event.ConnectStatusEvent;
import com.moko.ble.lib.event.OrderTaskResponseEvent;
import com.moko.ble.lib.task.OrderTask;
import com.moko.ble.lib.task.OrderTaskResponse;
import com.moko.ble.lib.utils.MokoUtils;
import com.moko.lw003pro.au325.R;
import com.moko.lw003pro.au325.activity.BaseActivity;
import com.moko.lw003pro.au325.databinding.Lw003ProActivityFilterAu325Binding;
import com.moko.lw003pro.au325.databinding.Lw003ProActivityFilterBxpTagIdBinding;
import com.moko.lw003pro.au325.utils.ToastUtils;
import com.moko.support.lw003pro.LoRaLW003PROMokoSupport;
import com.moko.support.lw003pro.OrderTaskAssembler;
import com.moko.support.lw003pro.entity.OrderCHAR;
import com.moko.support.lw003pro.entity.ParamsKeyEnum;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FilterAU325Activity extends BaseActivity {

    private Lw003ProActivityFilterAu325Binding mBind;

    private boolean savedParamsError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mBind = Lw003ProActivityFilterAu325Binding.inflate(getLayoutInflater());
        setContentView(mBind.getRoot());
        EventBus.getDefault().register(this);
        showSyncingProgressDialog();
        mBind.cbEnable.postDelayed(() -> {
            List<OrderTask> orderTasks = new ArrayList<>();
            orderTasks.add(OrderTaskAssembler.getFilterAU325Enable());
            orderTasks.add(OrderTaskAssembler.getFilterAU325BtnClick());
            orderTasks.add(OrderTaskAssembler.getFilterAU325BtnClickTwo());
            orderTasks.add(OrderTaskAssembler.getFilterAU325BtnClickMax());
            LoRaLW003PROMokoSupport.getInstance().sendOrder(orderTasks.toArray(new OrderTask[]{}));
        }, 500);
    }

    @Subscribe(threadMode = ThreadMode.POSTING, priority = 400)
    public void onConnectStatusEvent(ConnectStatusEvent event) {
        final String action = event.getAction();
        runOnUiThread(() -> {
            if (MokoConstants.ACTION_DISCONNECTED.equals(action)) {
                finish();
            }
        });
    }

    @Subscribe(threadMode = ThreadMode.POSTING, priority = 400)
    public void onOrderTaskResponseEvent(OrderTaskResponseEvent event) {
        final String action = event.getAction();
        if (!MokoConstants.ACTION_CURRENT_DATA.equals(action))
            EventBus.getDefault().cancelEventDelivery(event);
        runOnUiThread(() -> {
            if (MokoConstants.ACTION_ORDER_TIMEOUT.equals(action)) {
            }
            if (MokoConstants.ACTION_ORDER_FINISH.equals(action)) {
                dismissSyncProgressDialog();
            }
            if (MokoConstants.ACTION_ORDER_RESULT.equals(action)) {
                OrderTaskResponse response = event.getResponse();
                OrderCHAR orderCHAR = (OrderCHAR) response.orderCHAR;
                int responseType = response.responseType;
                byte[] value = response.responseValue;
                switch (orderCHAR) {
                    case CHAR_PARAMS:
                        if (value.length >= 5) {
                            int header = value[0] & 0xFF;// 0xED
                            int flag = value[1] & 0xFF;// read or write
                            int cmd = MokoUtils.toInt(Arrays.copyOfRange(value, 2, 4));
                            if (header != 0xED)
                                return;
                            ParamsKeyEnum configKeyEnum = ParamsKeyEnum.fromParamKey(cmd);
                            if (configKeyEnum == null) {
                                return;
                            }
                            int length = value[4] & 0xFF;
                            if (flag == 0x01) {
                                // write
                                int result = value[5] & 0xFF;
                                switch (configKeyEnum) {
                                    case KEY_FILTER_AU325_ENABLE:
                                    case KEY_FILTER_AU325_BTN_CLICK:
                                    case KEY_FILTER_AU325_BTN_CLICK_TWO:
                                        if (result != 1) {
                                            savedParamsError = true;
                                        }
                                        break;
                                    case KEY_FILTER_AU325_BTN_CLICK_MAX:
                                        if (result != 1) {
                                            savedParamsError = true;
                                        }
                                        if (savedParamsError) {
                                            ToastUtils.showToast(FilterAU325Activity.this, "Opps！Save failed. Please check the input characters and try again.");
                                        } else {
                                            ToastUtils.showToast(this, "Save Successfully！");
                                        }
                                        break;
                                }
                            }
                            if (flag == 0x00) {
                                // read
                                switch (configKeyEnum) {
                                    case KEY_FILTER_AU325_ENABLE:
                                        if (length > 0) {
                                            int enable = value[5] & 0xFF;
                                            mBind.cbEnable.setChecked(enable == 1);
                                        }
                                        break;
                                    case KEY_FILTER_AU325_BTN_CLICK:
                                        if (length > 0) {
                                            int enable = value[5] & 0xFF;
                                            mBind.cbIdentifiedBtnClick.setChecked(enable == 1);
                                        }
                                        break;
                                    case KEY_FILTER_AU325_BTN_CLICK_TWO:
                                        if (length > 0) {
                                            int enable = value[5] & 0xFF;
                                            mBind.cbTwoBtnInfo.setChecked(enable == 1);
                                        }
                                        break;
                                    case KEY_FILTER_AU325_BTN_CLICK_MAX:
                                        if (length > 0) {
                                            int max = MokoUtils.toInt(Arrays.copyOfRange(value, 5, 5 + length));
                                            mBind.etMax.setText(String.valueOf(max));
                                        }
                                        break;

                                }
                            }
                        }
                        break;
                }
            }
        });
    }

    public void onSave(View view) {
        if (isWindowLocked())
            return;
        if (isValid()) {
            showSyncingProgressDialog();
            saveParams();
        } else {
            ToastUtils.showToast(this, "Para error!");
        }
    }


    private void saveParams() {
        savedParamsError = false;
        int max = Integer.parseInt(mBind.etMax.getText().toString());
        List<OrderTask> orderTasks = new ArrayList<>();
        orderTasks.add(OrderTaskAssembler.setFilterAU325Enable(mBind.cbEnable.isChecked() ? 1 : 0));
        orderTasks.add(OrderTaskAssembler.setFilterAU325BtnClick(mBind.cbIdentifiedBtnClick.isChecked() ? 1 : 0));
        orderTasks.add(OrderTaskAssembler.setFilterAU325BtnClickTwo(mBind.cbTwoBtnInfo.isChecked() ? 1 : 0));
        orderTasks.add(OrderTaskAssembler.setFilterAU325BtnClickMax(max));
        LoRaLW003PROMokoSupport.getInstance().sendOrder(orderTasks.toArray(new OrderTask[]{}));
    }

    private boolean isValid() {
        String maxStr = mBind.etMax.getText().toString();
        if (TextUtils.isEmpty(maxStr)) return false;
        int max = Integer.parseInt(maxStr);
        if (max < 1 || max > 600) return false;
        return true;
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        EventBus.getDefault().unregister(this);
    }


    public void onBack(View view) {
        backHome();
    }

    @Override
    public void onBackPressed() {
        backHome();
    }

    private void backHome() {
        setResult(RESULT_OK);
        finish();
    }
}
