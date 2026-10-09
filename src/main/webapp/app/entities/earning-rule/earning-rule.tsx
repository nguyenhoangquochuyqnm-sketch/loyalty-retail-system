import React, { useEffect, useState } from 'react';
import { Button, Table } from 'react-bootstrap';
import { JhiItemCount, JhiPagination, TextFormat, Translate, getPaginationState } from 'react-jhipster';
import { Link, useLocation, useNavigate } from 'react-router';

import { faSort, faSortDown, faSortUp } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_LOCAL_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';
import { overridePaginationStateWithQueryParams } from 'app/shared/util/entity-utils';
import { ASC, DESC, ITEMS_PER_PAGE, SORT } from 'app/shared/util/pagination.constants';

import { getEntities } from './earning-rule.reducer';

export const EarningRule = () => {
  const dispatch = useAppDispatch();

  const pageLocation = useLocation();
  const navigate = useNavigate();

  const [paginationState, setPaginationState] = useState(
    overridePaginationStateWithQueryParams(getPaginationState(pageLocation, ITEMS_PER_PAGE, 'id'), pageLocation.search),
  );

  const earningRuleList = useAppSelector(state => state.earningRule.entities);
  const loading = useAppSelector(state => state.earningRule.loading);
  const totalItems = useAppSelector(state => state.earningRule.totalItems);

  const getAllEntities = () => {
    dispatch(
      getEntities({
        page: paginationState.activePage - 1,
        size: paginationState.itemsPerPage,
        sort: `${paginationState.sort},${paginationState.order}`,
      }),
    );
  };

  const sortEntities = () => {
    getAllEntities();
    const endURL = `?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`;
    if (pageLocation.search !== endURL) {
      navigate(`${pageLocation.pathname}${endURL}`);
    }
  };

  useEffect(() => {
    sortEntities();
  }, [paginationState.activePage, paginationState.order, paginationState.sort]);

  useEffect(() => {
    const params = new URLSearchParams(pageLocation.search);
    const page = params.get('page');
    const sort = params.get(SORT);
    if (page && sort) {
      const sortSplit = sort.split(',');
      setPaginationState({
        ...paginationState,
        activePage: +page,
        sort: sortSplit[0],
        order: sortSplit[1],
      });
    }
  }, [pageLocation.search]);

  const sort = p => () => {
    setPaginationState({
      ...paginationState,
      order: paginationState.order === ASC ? DESC : ASC,
      sort: p,
    });
  };

  const handlePagination = currentPage =>
    setPaginationState({
      ...paginationState,
      activePage: currentPage,
    });

  const handleSyncList = () => {
    sortEntities();
  };

  const getSortIconByFieldName = (fieldName: string) => {
    const sortFieldName = paginationState.sort;
    const { order } = paginationState;
    if (sortFieldName !== fieldName) {
      return faSort;
    }
    return order === ASC ? faSortUp : faSortDown;
  };

  return (
    <div>
      <h2 id="earning-rule-heading" data-cy="EarningRuleHeading">
        <Translate contentKey="loyaltySystemApp.earningRule.home.title">Earning Rules</Translate>
        <div className="d-flex justify-content-end">
          <Button className="me-2" variant="info" onClick={handleSyncList} disabled={loading}>
            <FontAwesomeIcon icon="sync" spin={loading} />{' '}
            <Translate contentKey="loyaltySystemApp.earningRule.home.refreshListLabel">Refresh List</Translate>
          </Button>
          <Link to="/earning-rule/new" className="btn btn-primary jh-create-entity" id="jh-create-entity" data-cy="entityCreateButton">
            <FontAwesomeIcon icon="plus" />
            &nbsp;
            <Translate contentKey="loyaltySystemApp.earningRule.home.createLabel">Create new Earning Rule</Translate>
          </Link>
        </div>
      </h2>
      <div className="table-responsive">
        {earningRuleList?.length > 0 ? (
          <Table responsive>
            <thead>
              <tr>
                <th className="hand" onClick={sort('id')}>
                  <Translate contentKey="loyaltySystemApp.earningRule.id">ID</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('id')} />
                </th>
                <th className="hand" onClick={sort('name')}>
                  <Translate contentKey="loyaltySystemApp.earningRule.name">Name</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('name')} />
                </th>
                <th className="hand" onClick={sort('amountPerPoint')}>
                  <Translate contentKey="loyaltySystemApp.earningRule.amountPerPoint">Amount Per Point</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('amountPerPoint')} />
                </th>
                <th className="hand" onClick={sort('timeFrom')}>
                  <Translate contentKey="loyaltySystemApp.earningRule.timeFrom">Time From</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('timeFrom')} />
                </th>
                <th className="hand" onClick={sort('timeTo')}>
                  <Translate contentKey="loyaltySystemApp.earningRule.timeTo">Time To</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('timeTo')} />
                </th>
                <th className="hand" onClick={sort('validFrom')}>
                  <Translate contentKey="loyaltySystemApp.earningRule.validFrom">Valid From</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('validFrom')} />
                </th>
                <th className="hand" onClick={sort('validTo')}>
                  <Translate contentKey="loyaltySystemApp.earningRule.validTo">Valid To</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('validTo')} />
                </th>
                <th className="hand" onClick={sort('status')}>
                  <Translate contentKey="loyaltySystemApp.earningRule.status">Status</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('status')} />
                </th>
                <th className="hand" onClick={sort('version')}>
                  <Translate contentKey="loyaltySystemApp.earningRule.version">Version</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('version')} />
                </th>
                <th>
                  <Translate contentKey="loyaltySystemApp.earningRule.category">Category</Translate> <FontAwesomeIcon icon="sort" />
                </th>
                <th />
              </tr>
            </thead>
            <tbody>
              {earningRuleList.map(earningRule => (
                <tr key={`entity-${earningRule.id}`} data-cy="entityTable">
                  <td>
                    <Button as={Link as any} to={`/earning-rule/${earningRule.id}`} variant="link" size="sm">
                      {earningRule.id}
                    </Button>
                  </td>
                  <td>{earningRule.name}</td>
                  <td>{earningRule.amountPerPoint}</td>
                  <td>{earningRule.timeFrom}</td>
                  <td>{earningRule.timeTo}</td>
                  <td>
                    {earningRule.validFrom ? <TextFormat type="date" value={earningRule.validFrom} format={APP_LOCAL_DATE_FORMAT} /> : null}
                  </td>
                  <td>
                    {earningRule.validTo ? <TextFormat type="date" value={earningRule.validTo} format={APP_LOCAL_DATE_FORMAT} /> : null}
                  </td>
                  <td>
                    <Translate contentKey={`loyaltySystemApp.RuleStatus.${earningRule.status}`} />
                  </td>
                  <td>{earningRule.version}</td>
                  <td>
                    {earningRule.category ? (
                      <Link to={`/product-category/${earningRule.category.id}`}>{earningRule.category.name}</Link>
                    ) : (
                      ''
                    )}
                  </td>
                  <td className="text-end">
                    <div className="btn-group flex-btn-group-container">
                      <Button
                        as={Link as any}
                        to={`/earning-rule/${earningRule.id}`}
                        variant="info"
                        size="sm"
                        data-cy="entityDetailsButton"
                      >
                        <FontAwesomeIcon icon="eye" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.view">View</Translate>
                        </span>
                      </Button>
                      <Button
                        as={Link as any}
                        to={`/earning-rule/${earningRule.id}/edit?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`}
                        variant="primary"
                        size="sm"
                        data-cy="entityEditButton"
                      >
                        <FontAwesomeIcon icon="pencil-alt" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.edit">Edit</Translate>
                        </span>
                      </Button>
                      <Button
                        onClick={() =>
                          (globalThis.location.href = `/earning-rule/${earningRule.id}/delete?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`)
                        }
                        variant="danger"
                        size="sm"
                        data-cy="entityDeleteButton"
                      >
                        <FontAwesomeIcon icon="trash" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.delete">Delete</Translate>
                        </span>
                      </Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        ) : (
          !loading && (
            <div className="alert alert-warning">
              <Translate contentKey="loyaltySystemApp.earningRule.home.notFound">No Earning Rules found</Translate>
            </div>
          )
        )}
      </div>
      {totalItems ? (
        <div className={earningRuleList && earningRuleList.length > 0 ? '' : 'd-none'}>
          <div className="justify-content-center d-flex">
            <JhiItemCount page={paginationState.activePage} total={totalItems} itemsPerPage={paginationState.itemsPerPage} i18nEnabled />
          </div>
          <div className="justify-content-center d-flex">
            <JhiPagination
              activePage={paginationState.activePage}
              onSelect={handlePagination}
              maxButtons={5}
              itemsPerPage={paginationState.itemsPerPage}
              totalItems={totalItems}
            />
          </div>
        </div>
      ) : (
        ''
      )}
    </div>
  );
};

export default EarningRule;
