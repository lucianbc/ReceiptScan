package com.lucianbc.receiptscan.infrastructure.repository

import com.lucianbc.receiptscan.domain.export.Export
import com.lucianbc.receiptscan.domain.export.ExportRepository
import com.lucianbc.receiptscan.domain.export.Session
import com.lucianbc.receiptscan.domain.export.Status
import com.lucianbc.receiptscan.infrastructure.dao.AppDao
import com.lucianbc.receiptscan.infrastructure.dao.Converters
import com.lucianbc.receiptscan.infrastructure.entities.ExportEntity
import io.reactivex.Flowable
import java.util.*
import javax.inject.Inject

class ExportRepositoryImpl internal constructor(
    private val appDao: AppDao,
    private val timeZone: TimeZone
) : ExportRepository {

    @Inject constructor(appDao: AppDao) : this(appDao, TimeZone.getDefault())

    override fun persist(session: Session, status: Status) =
        session.run {
            ExportEntity(
                id,
                firstDate,
                lastDate,
                content,
                format,
                status,
                "",
                Date()
            )
        }.let(appDao::insert)

    override fun linst(): Flowable<List<Export>> {
        return appDao.selectExports()
    }

    override fun getTextReceiptsBeteewn(firstDate: Date, lastDate: Date) =
        appDao.getTextReceiptsBetween(
            startOfDayEpochSeconds(firstDate, timeZone),
            startOfNextDayEpochSeconds(lastDate, timeZone)
        )

    override fun getImageReceiptsBetween(firstDate: Date, lastDate: Date) =
        appDao.getImageReceiptsBetween(
            startOfDayEpochSeconds(firstDate, timeZone),
            startOfNextDayEpochSeconds(lastDate, timeZone)
        )

    override fun updateStatus(id: String, status: Status) = appDao.updateStatus(id, status)

    override fun updateStatus(id: String, status: Status, downloadLink: String) =
        appDao.updateStatusAndLink(id, status, downloadLink)

    companion object {
        internal fun startOfDayEpochSeconds(date: Date, timeZone: TimeZone = TimeZone.getDefault()): Long {
            val cal = Calendar.getInstance(timeZone).apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return Converters.toTimestamp(cal.time)!!
        }

        internal fun startOfNextDayEpochSeconds(date: Date, timeZone: TimeZone = TimeZone.getDefault()): Long {
            val cal = Calendar.getInstance(timeZone).apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_MONTH, 1)
            }
            return Converters.toTimestamp(cal.time)!!
        }
    }
}