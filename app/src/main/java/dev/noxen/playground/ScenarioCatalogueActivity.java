package dev.noxen.playground;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.CountDownLatch;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ScenarioCatalogueActivity extends AppCompatActivity {
    static final String EXTRA_CATEGORY = "category";
    static final String ACTIVITIES = "activities";
    static final String BROADCASTS = "broadcasts";
    static final String SERVICES = "services";
    static final String PENDING_INTENTS = "pending_intents";
    static final String PROVIDERS = "providers";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_catalogue);
        setClickListener(R.id.btnProviderLab, v -> startActivity(new Intent(this, ProviderLabActivity.class)));
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        setClickListener(R.id.btnStartActivityWithExtras, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Activity1");

            Bundle nestedBundle = new Bundle();
            nestedBundle.putString("bundle_key", "Inside a bundle");
            nestedBundle.putStringArray("bundle_tags", new String[]{"one", "two"});

            ArrayList<Integer> bundleCounts = new ArrayList<>();
            bundleCounts.add(3);
            bundleCounts.add(5);
            nestedBundle.putIntegerArrayList("bundle_counts", bundleCounts);

            HashMap<String, String> serializableMap = new HashMap<>();
            serializableMap.put("opaque_key", "opaque_value");

            Intent nestedIntent = new Intent();
            nestedIntent.setAction("dev.noxen.playground.NESTED");
            nestedIntent.putExtra("a", "a");

            Intent deeplyNestedIntent = new Intent();
            deeplyNestedIntent.setAction("dev.noxen.playground.DEEPLY_NESTED");
            deeplyNestedIntent.putExtra("depth", 2);
            nestedIntent.putExtra("next", deeplyNestedIntent);

            intent.putExtra("intent", nestedIntent);
            intent.putExtra("my_parcelable", Uri.parse("https://android.com"));      // Parcelable
            intent.putExtra("my_byte", (byte) 1);                  // byte
            intent.putExtra("my_charsequence", (CharSequence) "Hello"); // CharSequence
            intent.putExtra("my_int", 42);                         // int
            intent.putExtra("my_int_array", new int[]{1, 2, 3});  // int[]
            intent.putExtra("my_bundle", nestedBundle);            // Bundle
            intent.putExtra("my_double", 3.14159);                 // double
            intent.putExtra("my_boolean", true);                   // boolean
            intent.putExtra("my_string", "test string");           // String
            intent.putExtra("my_long", 100L);                      // long
            intent.putExtra("my_char", 'A');                       // char
            intent.putExtra("my_serializable", serializableMap);  // unsupported Serializable
            intent.putExtra("my_float", 1.2f);                     // float
            intent.putExtra("my_short", (short) 5);                // short

            startActivity(intent);
        });
        setClickListener(R.id.btnStartActivityForResultWithOptions, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Activity2");
            startActivityForResult(intent, 100, null);
        });
        setClickListener(R.id.btnStartActivityForResultCallback, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Activity4");
            startActivityForResult(intent, 100);
        });
        setClickListener(R.id.btnStartActivitySingleTaskTwice, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Activity5");
            intent.putExtra("Number", "First");
            startActivity(intent);
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                Intent intent2 = new Intent();
                intent2.setClassName("dev.noxen.playground", "dev.noxen.playground.Activity5");
                intent2.putExtra("Number", "Second");
                startActivity(intent2);
            }, 3000);
        });
        setClickListener(R.id.btnSendBroadcast, v -> {
           Intent intent = new Intent();
           intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver1");
           intent.putExtra("test", "test");
           intent.addCategory(Intent.CATEGORY_DEFAULT);
           intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
           sendBroadcast(intent);
        });
        setClickListener(R.id.btnSendBroadcastProtectedReceiver, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver2");
            intent.putExtra("permission_case", "protected_receiver");
            sendBroadcast(intent);
        });
        setClickListener(R.id.btnSendBroadcastReceiverPermission, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver1");
            intent.putExtra("permission_case", "receiver_permission");
            sendBroadcast(intent, "dev.noxen.playground.permission.RECEIVE_BROADCAST");
        });
        setClickListener(R.id.btnSendBroadcastWithPermission, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver2");
            intent.putExtra("permission_case", "both_permissions");
            sendBroadcast(intent, "dev.noxen.playground.permission.RECEIVE_BROADCAST");
        });
        setClickListener(R.id.btnDynamicReceiverBroadcast, v -> sendToDynamicReceiver(false));
        setClickListener(R.id.btnDynamicReceiverBroadcastScoped, v -> sendToDynamicReceiver(true));
        setClickListener(R.id.btnSendOrderedBroadcast, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver1");
            sendOrderedBroadcast(intent, null);
        });
        setClickListener(R.id.btnSendOrderedBroadcastWithResultReceiver, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver1");
            sendOrderedBroadcast(intent, null, new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    Toast.makeText(context, "Broadcast received in MainActivity", Toast.LENGTH_SHORT).show();
                }
            }, null, 0, null, null);
        });
        setClickListener(R.id.btnSendOrderedBroadcastWithReceiverPermissionApi30, v -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                Intent intent = new Intent();
                intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver1");
                sendOrderedBroadcast(intent, (String) null, (String) null, new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context, Intent intent) {
                        Toast.makeText(context, "Broadcast received in MainActivity", Toast.LENGTH_SHORT).show();
                    }
                }, null, 0, null, null);
            }
        });
        setClickListener(R.id.btnSendOrderedBroadcastWithFlagsApi30, v -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                Intent intent = new Intent();
                intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver1");
                sendOrderedBroadcast(intent, 0, null, null, new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context, Intent intent) {
                        Toast.makeText(context, "Broadcast received in MainActivity", Toast.LENGTH_SHORT).show();
                    }
                }, null, null, null, null);
            }
        });
        setClickListener(R.id.btnSendOrderedBroadcastWithOptionsApi34, v -> {
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                Intent intent = new Intent();
                intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver1");
                Bundle options = new Bundle();
                sendOrderedBroadcast(intent, null, options);
            }
        });
        setClickListener(R.id.btnSendOrderedBroadcastWithOptionsAndReceiverApi34, v -> {
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                Intent intent = new Intent();
                intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver1");
                Bundle options = new Bundle();
                sendOrderedBroadcast(intent, null, options, new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context, Intent intent) {
                        Toast.makeText(context, "Broadcast received in MainActivity", Toast.LENGTH_SHORT).show();
                    }
                }, null, 0, null, null);
            }
        });
        setClickListener(R.id.btnStartService, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Service1");
            startService(intent);
        });
        setClickListener(R.id.btnStartForegroundService, v -> {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                Intent intent = new Intent();
                intent.setClassName("dev.noxen.playground", "dev.noxen.playground.ForegroundService1");
                startForegroundService(intent);
            }
        });
        setClickListener(R.id.btnBindService, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Service1");
            bindService(intent, new android.content.ServiceConnection() {
                @Override public void onServiceConnected(android.content.ComponentName n, android.os.IBinder s) {}
                @Override public void onServiceDisconnected(android.content.ComponentName n) {}
            }, BIND_AUTO_CREATE);
        });
        setClickListener(R.id.btnBindServiceWithExecutorApi29, v -> {
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                Intent intent = new Intent();
                intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Service1");
                bindService(intent, BIND_AUTO_CREATE, getMainExecutor(), new android.content.ServiceConnection() {
                    @Override public void onServiceConnected(android.content.ComponentName n, android.os.IBinder s) {}
                    @Override public void onServiceDisconnected(android.content.ComponentName n) {}
                });
            }
        });
        setClickListener(R.id.btnBindServiceWithFlagsApi34, v -> {
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                Intent intent = new Intent();
                intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Service1");
                bindService(intent, new android.content.ServiceConnection() {
                    @Override public void onServiceConnected(android.content.ComponentName n, android.os.IBinder s) {}
                    @Override public void onServiceDisconnected(android.content.ComponentName n) {}
                }, Context.BindServiceFlags.of(BIND_AUTO_CREATE));
            }
        });
        setClickListener(R.id.btnBindServiceWithFlagsExecutorApi34, v -> {
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                Intent intent = new Intent();
                intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Service1");
                bindService(intent, Context.BindServiceFlags.of(BIND_AUTO_CREATE), getMainExecutor(), new android.content.ServiceConnection() {
                    @Override public void onServiceConnected(android.content.ComponentName n, android.os.IBinder s) {}
                    @Override public void onServiceDisconnected(android.content.ComponentName n) {}
                });
            }
        });
        setClickListener(R.id.btnSendBroadcastWithOptionsApi34, v -> {
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                Intent intent = new Intent();
                intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver1");
                intent.putExtra("test", "test");
                Bundle options = new Bundle();
                options.putInt("delivery_group_policy", 0);
                sendBroadcast(intent, null, options);
            }
        });
        setClickListener(R.id.btnStartActivityForSetResult, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Activity7");
            startActivityForResult(intent, 100);
        });
        setClickListener(R.id.btnContextStartActivity, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Activity2");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getApplicationContext().startActivity(intent);
        });
        setClickListener(R.id.btnContextStartActivityWithBundle, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Activity2");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Bundle bundle = new Bundle();
            bundle.putString("source", "ContextWrapper");
            getApplicationContext().startActivity(intent, bundle);
        });
        setClickListener(R.id.btnNestedIntent, v -> {
            Intent next = new Intent(this, Activity1.class);
            next.setAction("dev.noxen.playground.NESTED_DESTINATION");
            next.setDataAndType(Uri.parse("https://example.com/original"), "text/plain");
            next.putExtra("marker", "nested payload");
            Intent wrapper = new Intent(this, Activity1.class);
            wrapper.setAction("dev.noxen.playground.FORWARD_NESTED");
            wrapper.putExtra("next", next);
            Bundle payload = new Bundle();
            payload.putParcelable("next", new Intent(next).putExtra("marker", "bundle payload"));
            payload.putString("neighbor", "keep");
            wrapper.putExtra("payload", payload);
            Intent container = new Intent();
            container.putExtra("next", new Intent(next).putExtra("marker", "intent payload"));
            wrapper.putExtra("container", container);
            ClipData clip = new ClipData("nested intents", new String[]{"text/vnd.android.intent", "text/plain"},
                    new ClipData.Item(new Intent(next).putExtra("marker", "clip payload")));
            clip.addItem(new ClipData.Item("keep this item"));
            wrapper.setClipData(clip);
            wrapper.setSelector(new Intent(this, Activity2.class).setAction("dev.noxen.playground.NESTED_SELECTOR"));
            startActivity(wrapper);
        });
        setClickListener(R.id.btnSelectorActive, v -> {
            Intent intent = new Intent("dev.noxen.playground.SELECTOR_ACTIVE_PAYLOAD");
            intent.putExtra("selector_case", "active");

            Intent selector = new Intent("dev.noxen.playground.SELECTOR_ACTIVE_ROUTE");
            selector.setClass(this, Activity1.class);
            intent.setSelector(selector);
            startActivity(intent);
        });
        setClickListener(R.id.btnSelectorIgnored, v -> {
            Intent intent = new Intent("dev.noxen.playground.SELECTOR_IGNORED_PAYLOAD");
            intent.setClass(this, Activity1.class);
            intent.putExtra("selector_case", "ignored");

            Intent selector = new Intent("dev.noxen.playground.SELECTOR_IGNORED_ROUTE");
            selector.setClass(this, Activity2.class);
            intent.setSelector(selector);
            startActivity(intent);
        });
        setClickListener(R.id.btnSelectorRedundant, v -> {
            Intent intent = new Intent("dev.noxen.playground.SELECTOR_REDUNDANT_PAYLOAD");
            intent.setClass(this, Activity1.class);
            intent.putExtra("selector_case", "redundant");

            Intent selector = new Intent("dev.noxen.playground.SELECTOR_REDUNDANT_ROUTE");
            selector.setClass(this, Activity1.class);
            intent.setSelector(selector);
            startActivity(intent);
        });
        setClickListener(R.id.btnClipDataUris, v -> {
            Intent intent = new Intent("dev.noxen.playground.CLIP_URI");
            intent.setClass(this, Activity1.class);
            ClipData clip = ClipData.newRawUri("shared documents",
                    Uri.parse("content://dev.noxen.playground.split/shared/report-1"));
            clip.addItem(new ClipData.Item(
                    Uri.parse("content://dev.noxen.playground.split/shared/report-2")));
            intent.setClipData(clip);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        });
        setClickListener(R.id.btnClipDataNested, v -> {
            Intent nested = new Intent("dev.noxen.playground.CLIP_NESTED");
            nested.putExtra("nested_key", "inside ClipData");
            nested.setClipData(ClipData.newPlainText("inner clip", "inner text"));

            Intent intent = new Intent("dev.noxen.playground.CLIP_COMPLEX");
            intent.setClass(this, Activity1.class);
            intent.setClipData(new ClipData("mixed clip", new String[]{"text/html"},
                    new ClipData.Item("visible text", "<b>visible text</b>", nested, null)));
            startActivity(intent);
        });
        setClickListener(R.id.btnPendingIntentActivity, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Activity2");
            intent.putExtra("pending_source", "getActivity");
            PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        });
        setClickListener(R.id.btnPendingIntentBroadcast, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver1");
            intent.putExtra("pending_source", "getBroadcast");
            PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        });
        setClickListener(R.id.btnPendingIntentService, v -> {
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Service1");
            intent.putExtra("pending_source", "getService");
            PendingIntent.getService(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        });
        setClickListener(R.id.btnAttackSurfaceExplicitExportedActivity, v -> {
            // Explicit intent: ComponentName is set → Noxen shows "Explicit"
            // Activity8 is exported → Noxen shows "Exported" on getIntent()
            startActivity(new Intent(this, Activity8.class));
        });
        setClickListener(R.id.btnAttackSurfaceImplicitExportedActivity, v -> {
            // Implicit intent: no ComponentName, resolved by Android → Noxen shows "Implicit"
            // Activity8 matches the filter and is exported → Noxen shows "Exported" on getIntent()
            startActivity(new Intent("dev.noxen.playground.action.ATTACK_TEST"));
        });
        setClickListener(R.id.btnAttackSurfaceExplicitNotExportedActivity, v -> {
            // Explicit intent: ComponentName is set → Noxen shows "Explicit"
            // Activity9 is not exported → Noxen shows "Not exported" on getIntent()
            startActivity(new Intent(this, Activity9.class));
        });
        setClickListener(R.id.btnAttackSurfaceDangerousPermissionReceiver, v -> {
            // Target requires a dangerous-level permission → Noxen shows "(dangerous)"
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.DangerousPermissionReceiver");
            sendBroadcast(intent);
        });
        setClickListener(R.id.btnAttackSurfaceUnresolvedPermissionReceiver, v -> {
            // Target requires a permission no package defines → Noxen shows "(unresolved)"
            Intent intent = new Intent();
            intent.setClassName("dev.noxen.playground", "dev.noxen.playground.UnresolvedPermissionReceiver");
            sendBroadcast(intent);
        });
        setClickListener(R.id.btnConcurrentBroadcasts2, v -> fireConcurrentBroadcasts(2));
        setClickListener(R.id.btnConcurrentBroadcasts5, v -> fireConcurrentBroadcasts(5));

        int api = android.os.Build.VERSION.SDK_INT;
        disableViewsIfUnsupported(api, 26, R.id.btnStartForegroundService);
        disableViewsIfUnsupported(api, 29, R.id.btnBindServiceWithExecutorApi29);
        disableViewsIfUnsupported(
                api,
                30,
                R.id.btnSendOrderedBroadcastWithReceiverPermissionApi30,
                R.id.btnSendOrderedBroadcastWithFlagsApi30
        );
        disableViewsIfUnsupported(
                api,
                34,
                R.id.btnSendBroadcastWithOptionsApi34,
                R.id.btnSendOrderedBroadcastWithOptionsApi34,
                R.id.btnSendOrderedBroadcastWithOptionsAndReceiverApi34,
                R.id.btnBindServiceWithFlagsApi34,
                R.id.btnBindServiceWithFlagsExecutorApi34
        );
        showCategory(getIntent().getStringExtra(EXTRA_CATEGORY));
    }

    private void showCategory(String requested) {
        String category = requested;
        if (!BROADCASTS.equals(category) && !SERVICES.equals(category)
                && !PENDING_INTENTS.equals(category) && !PROVIDERS.equals(category))
            category = ACTIVITIES;
        boolean activities = ACTIVITIES.equals(category);
        boolean broadcasts = BROADCASTS.equals(category);
        boolean services = SERVICES.equals(category);
        boolean pending = PENDING_INTENTS.equals(category);
        boolean providers = PROVIDERS.equals(category);

        TextView title = findViewById(R.id.textView);
        title.setText(activities ? "Activities" : broadcasts ? "Broadcasts" : services ? "Services"
                : pending ? "PendingIntents" : "Providers");

        showGroup(activities, R.id.headingActivity, R.id.btnStartActivityWithExtras,
                R.id.btnStartActivityForResultWithOptions, R.id.btnStartActivityForSetResult,
                R.id.btnStartActivityForResultCallback, R.id.btnStartActivitySingleTaskTwice,
                R.id.btnContextStartActivity, R.id.btnContextStartActivityWithBundle,
                R.id.btnNestedIntent, R.id.headingSelectors, R.id.btnSelectorActive,
                R.id.btnSelectorIgnored, R.id.btnSelectorRedundant, R.id.headingClipData,
                R.id.btnClipDataUris, R.id.btnClipDataNested,
                R.id.btnAttackSurfaceExplicitExportedActivity,
                R.id.btnAttackSurfaceImplicitExportedActivity,
                R.id.btnAttackSurfaceExplicitNotExportedActivity);
        showGroup(broadcasts, R.id.headingBroadcast, R.id.btnSendBroadcast,
                R.id.btnSendBroadcastProtectedReceiver, R.id.btnSendBroadcastReceiverPermission,
                R.id.btnSendBroadcastWithPermission, R.id.btnSendBroadcastWithOptionsApi34,
                R.id.btnSendOrderedBroadcast, R.id.btnSendOrderedBroadcastWithResultReceiver,
                R.id.btnSendOrderedBroadcastWithReceiverPermissionApi30,
                R.id.btnSendOrderedBroadcastWithFlagsApi30,
                R.id.btnSendOrderedBroadcastWithOptionsApi34,
                R.id.btnSendOrderedBroadcastWithOptionsAndReceiverApi34,
                R.id.btnDynamicReceiverBroadcast, R.id.btnDynamicReceiverBroadcastScoped,
                R.id.headingConcurrency, R.id.btnConcurrentBroadcasts2,
                R.id.btnConcurrentBroadcasts5,
                R.id.btnAttackSurfaceDangerousPermissionReceiver,
                R.id.btnAttackSurfaceUnresolvedPermissionReceiver);
        showGroup(services, R.id.headingService, R.id.btnStartService,
                R.id.btnStartForegroundService, R.id.headingBindService,
                R.id.btnBindService, R.id.btnBindServiceWithExecutorApi29,
                R.id.btnBindServiceWithFlagsApi34, R.id.btnBindServiceWithFlagsExecutorApi34);
        showGroup(pending, R.id.headingPendingIntent, R.id.btnPendingIntentActivity,
                R.id.btnPendingIntentBroadcast, R.id.btnPendingIntentService);
        showGroup(providers, R.id.headingProvider, R.id.btnProviderLab);
        showGroup(activities || broadcasts, R.id.headingAttackSurface);
    }

    private void showGroup(boolean visible, int... ids) {
        for (int id : ids) findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /**
     * Fires `count` sendBroadcast calls simultaneously from `count` separate threads.
     * A CountDownLatch synchronises all threads so they call sendBroadcast at the
     * same time, producing genuinely concurrent hook events in the Frida agent.
     * Each intent carries "concurrent_index" (1-based) and "concurrent_total" extras
     * so the researcher can identify each member of the group in the proxy.
     */
    private void fireConcurrentBroadcasts(int count) {
        CountDownLatch latch = new CountDownLatch(count);
        for (int i = 0; i < count; i++) {
            final int index = i + 1;
            new Thread(() -> {
                latch.countDown();
                try {
                    latch.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                Intent intent = new Intent();
                intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Receiver1");
                intent.putExtra("concurrent_index", index);
                intent.putExtra("concurrent_total", count);
                sendBroadcast(intent);
            }).start();
        }
    }

    /**
     * Opens Activity6 (which registers a non-exported dynamic receiver) and, 3 s later,
     * sends it an implicit broadcast. Without setPackage() the broadcast is deliberately
     * left open: any installed app registered for the action would receive it too
     * (the data-leak case noxen shows as "IMPLICIT (any app)"). With setPackage() it
     * reaches only this app ("IMPLICIT (package-scoped)").
     */
    @SuppressLint("UnsafeImplicitIntentLaunch")  // the open broadcast is the scenario under test
    private void sendToDynamicReceiver(boolean packageScoped) {
        Intent intent = new Intent();
        intent.setClassName("dev.noxen.playground", "dev.noxen.playground.Activity6");
        startActivity(intent);

        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            Intent intent2 = new Intent(Activity6.DYNAMIC_RECEIVER_ACTION);
            intent2.putExtra("message", "Hello from MainActivity!");
            if (packageScoped) {
                intent2.setPackage(getPackageName());
            }
            sendBroadcast(intent2);
        }, 3000);
    }

    private void setClickListener(int viewId, View.OnClickListener listener) {
        findViewById(viewId).setOnClickListener(listener);
    }

    private void disableViewsIfUnsupported(int currentApi, int requiredApi, int... viewIds) {
        if (currentApi >= requiredApi) {
            return;
        }
        for (int viewId : viewIds) {
            View view = findViewById(viewId);
            view.setEnabled(false);
            view.setAlpha(0.4f);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
    }


}
